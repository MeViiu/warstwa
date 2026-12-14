package pl.warstwa.api.application.payment;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pl.warstwa.api.application.discount.DiscountService;
import pl.warstwa.api.application.notification.CustomerNotifications;
import pl.warstwa.api.domain.common.InvalidOperationException;
import pl.warstwa.api.domain.common.NotFoundException;
import pl.warstwa.api.domain.payment.Payment;
import pl.warstwa.api.domain.payment.PaymentKind;
import pl.warstwa.api.domain.payment.PaymentStatus;
import pl.warstwa.api.domain.payment.Refund;
import pl.warstwa.api.domain.payment.RefundMethod;
import pl.warstwa.api.domain.payment.Refundable;
import pl.warstwa.api.infrastructure.persistence.OrderRepository;
import pl.warstwa.api.infrastructure.persistence.PaymentRepository;
import pl.warstwa.api.infrastructure.persistence.PrintRequestRepository;
import pl.warstwa.api.infrastructure.persistence.RefundRepository;

import java.math.BigDecimal;
import java.time.Clock;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Zwroty pieniędzy za zamówienia ze sklepu i zlecenia druku. Opłacone online wracają przez operatora płatności,
 * opłacone ręcznie są tylko zapisywane (pieniądze oddaje się poza systemem). Zamówienie jest blokowane w bazie
 * na czas zwrotu, więc dwie osoby klikające jednocześnie nie oddadzą pieniędzy dwa razy.
 */
@Service
public class RefundService {

    private final OrderRepository orders;
    private final PrintRequestRepository printRequests;
    private final PaymentRepository payments;
    private final RefundRepository refunds;
    private final PaymentGateway gateway;
    private final DiscountService discounts;
    private final CustomerNotifications notifications;
    private final Clock clock;

    public RefundService(OrderRepository orders, PrintRequestRepository printRequests, PaymentRepository payments,
                         RefundRepository refunds, PaymentGateway gateway, DiscountService discounts,
                         CustomerNotifications notifications, Clock clock) {
        this.orders = orders;
        this.printRequests = printRequests;
        this.payments = payments;
        this.refunds = refunds;
        this.gateway = gateway;
        this.discounts = discounts;
        this.notifications = notifications;
        this.clock = clock;
    }

    @Transactional
    public Refund refundOrder(Long orderId, RefundCommand command, String user) {
        Refundable order = orders.findForUpdateByIdAndDeletedAtIsNull(orderId)
                .orElseThrow(() -> new NotFoundException("Zamówienie", orderId));
        return refund(PaymentKind.ORDER, order, command, user);
    }

    @Transactional
    public Refund refundPrint(Long requestId, RefundCommand command, String user) {
        Refundable request = printRequests.findForUpdateById(requestId)
                .filter(found -> found.getNumber() != null)
                .orElseThrow(() -> new NotFoundException("Zlecenie druku", requestId));
        return refund(PaymentKind.PRINT_REQUEST, request, command, user);
    }

    @Transactional(readOnly = true)
    public List<Refund> forOrder(Long orderId) {
        return orders.findByIdAndDeletedAtIsNull(orderId)
                .map(order -> refunds.findByKindAndReferenceOrderByIdDesc(PaymentKind.ORDER, order.getNumber()))
                .orElseThrow(() -> new NotFoundException("Zamówienie", orderId));
    }

    @Transactional(readOnly = true)
    public List<Refund> forPrint(Long requestId) {
        return printRequests.findById(requestId)
                .map(request -> refunds.findByKindAndReferenceOrderByIdDesc(PaymentKind.PRINT_REQUEST, request.getNumber()))
                .orElseThrow(() -> new NotFoundException("Zlecenie druku", requestId));
    }

    /**
     * Najpierw wszystkie sprawdzenia (kwota, powód, możliwość anulowania), dopiero potem pieniądze u operatora:
     * odrzucony zwrot niczego nie zmienia ani u nas, ani u klienta.
     */
    private Refund refund(PaymentKind kind, Refundable target, RefundCommand command, String user) {
        String reason = Refund.checkedReason(command.reason());
        if (command.cancel() && !target.canBeCancelled()) {
            throw new InvalidOperationException("Tego zamówienia nie można już anulować. Zwróć pieniądze bez anulowania.");
        }
        BigDecimal amount = command.amount() == null ? target.refundable() : command.amount();
        target.recordRefund(amount);
        Optional<Payment> payment = payments.findFirstByKindAndReferenceAndStatusOrderByIdDesc(kind, target.getNumber(),
                PaymentStatus.PAID);
        String key = UUID.randomUUID().toString();
        String providerReference = payment.map(paid -> refundOnline(paid, amount, key)).orElse(null);
        if (command.cancel()) {
            target.cancel(user, reason, clock);
            discounts.release(target.getDiscountCode());
        }
        Refund refund = refunds.save(new Refund(kind, target.getNumber(), amount, reason,
                payment.isPresent() ? RefundMethod.ONLINE : RefundMethod.MANUAL, providerReference, command.cancel(), user));
        notifications.refunded(target, refund);
        return refund;
    }

    private String refundOnline(Payment payment, BigDecimal amount, String key) {
        if (!payment.getProvider().equals(gateway.name())) {
            throw new InvalidOperationException("Płatność przyjął operator " + payment.getProvider()
                    + ", który nie jest teraz skonfigurowany. Zwróć pieniądze w jego panelu.");
        }
        payment.refund(amount);
        return gateway.refund(payment, amount, key);
    }
}
