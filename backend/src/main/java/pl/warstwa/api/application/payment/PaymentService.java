package pl.warstwa.api.application.payment;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pl.warstwa.api.application.notification.CustomerNotifications;
import pl.warstwa.api.application.quote.PrintRequestService;
import pl.warstwa.api.domain.common.InvalidOperationException;
import pl.warstwa.api.domain.common.NotFoundException;
import pl.warstwa.api.domain.order.CustomerOrder;
import pl.warstwa.api.domain.order.OrderStatus;
import pl.warstwa.api.domain.payment.Payment;
import pl.warstwa.api.domain.payment.PaymentKind;
import pl.warstwa.api.domain.quote.PrintRequest;
import pl.warstwa.api.infrastructure.payment.SandboxPaymentGateway;
import pl.warstwa.api.infrastructure.payment.StripeSignature;
import pl.warstwa.api.infrastructure.persistence.OrderRepository;
import pl.warstwa.api.infrastructure.persistence.PaymentRepository;
import pl.warstwa.api.infrastructure.persistence.PrintRequestRepository;
import pl.warstwa.api.infrastructure.security.ShopProperties;

import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.util.UUID;

/**
 * Płatności online za zamówienia ze sklepu i za potwierdzone zlecenia druku.
 * Kwotę zawsze liczy serwer; opłacenie zmienia status zamówienia i wysyła maila do klienta.
 */
@Service
public class PaymentService {

    /** Kto zmienia status zamówienia po płatności online; raporty po tym rozpoznają płatności online. */
    public static final String PAID_BY = "płatność online";
    private static final BigDecimal GROSZE = BigDecimal.valueOf(100);

    private final PaymentRepository payments;
    private final OrderRepository orders;
    private final PrintRequestRepository printRequests;
    private final PrintRequestService printRequestService;
    private final PaymentGateway gateway;
    private final PaymentProperties properties;
    private final CustomerNotifications notifications;
    private final ObjectMapper objectMapper;
    private final Clock clock;
    private final String shopUrl;

    public PaymentService(PaymentRepository payments, OrderRepository orders, PrintRequestRepository printRequests,
                          PrintRequestService printRequestService, PaymentGateway gateway,
                          PaymentProperties properties, CustomerNotifications notifications, ObjectMapper objectMapper,
                          ShopProperties shop, Clock clock) {
        this.payments = payments;
        this.orders = orders;
        this.printRequests = printRequests;
        this.printRequestService = printRequestService;
        this.gateway = gateway;
        this.properties = properties;
        this.notifications = notifications;
        this.objectMapper = objectMapper;
        this.clock = clock;
        this.shopUrl = shop.publicUrl() == null ? "" : shop.publicUrl().replaceAll("/+$", "");
    }

    /** Płatność za nowe zamówienie ze sklepu. */
    @Transactional
    public StartedPayment startForOrder(String number, String language) {
        CustomerOrder order = orders.findByNumberAndDeletedAtIsNull(number)
                .orElseThrow(() -> new NotFoundException("Zamówienie", number));
        if (order.getStatus() != OrderStatus.NEW) {
            throw new InvalidOperationException("To zamówienie jest już opłacone albo anulowane");
        }
        if (order.getCustomerEmail() == null) {
            throw new InvalidOperationException("Zamówienie nie ma adresu e-mail klienta");
        }
        return start(PaymentKind.ORDER, number, order.total(), order.getCustomerEmail(), "Zamówienie " + number, language);
    }

    /** Płatność za zlecenie druku: dopiero po potwierdzeniu przez pracownię i tylko z kodem klienta. */
    @Transactional
    public StartedPayment startForPrint(String number, String code, String language) {
        PrintRequest request = printRequestService.track(number, code);
        if (!request.canBePaid()) {
            throw new InvalidOperationException(request.isPaid() ? "To zlecenie jest już opłacone"
                    : "Zlecenie można opłacić po potwierdzeniu przez pracownię");
        }
        return start(PaymentKind.PRINT_REQUEST, request.getNumber(), request.total(), request.getCustomerEmail(),
                "Zlecenie druku " + request.getNumber(), language);
    }

    @Transactional(readOnly = true)
    public Payment status(String publicId) {
        return payments.findByPublicId(publicId).orElseThrow(() -> new NotFoundException("Płatność", publicId));
    }

    /** Wynik z testowej strony płatności. Działa tylko w trybie testowym. */
    @Transactional
    public Payment sandboxResult(String publicId, boolean paid) {
        Payment payment = status(publicId);
        if (!SandboxPaymentGateway.NAME.equals(payment.getProvider()) || !properties.sandbox()) {
            throw new NotFoundException("Płatność", publicId);
        }
        if (paid) {
            confirm(payment, payment.getAmount());
        } else {
            payment.markFailed();
        }
        return payment;
    }

    /**
     * Powiadomienie od Stripe. Bez poprawnego podpisu jest odrzucane; zdarzenia, których nie obsługujemy,
     * są przyjmowane bez skutków (Stripe nie powinien ich ponawiać).
     *
     * @return false, gdy podpis jest nieprawidłowy
     */
    @Transactional
    public boolean stripeEvent(String payload, String signature) {
        if (!StripeSignature.isValid(payload, signature, properties.stripeWebhookSecret(), clock.instant())) {
            return false;
        }
        JsonNode event = parse(payload);
        JsonNode session = event.path("data").path("object");
        String type = event.path("type").asText();
        String publicId = session.path("client_reference_id").asText(null);
        if (publicId == null) {
            return true;
        }
        payments.findByPublicId(publicId).ifPresent(payment -> {
            boolean completed = "checkout.session.completed".equals(type)
                    || "checkout.session.async_payment_succeeded".equals(type);
            if (completed && "paid".equals(session.path("payment_status").asText())) {
                payment.attachProviderPayment(session.path("payment_intent").asText(null));
                confirm(payment, BigDecimal.valueOf(session.path("amount_total").asLong())
                        .divide(GROSZE, 2, RoundingMode.UNNECESSARY));
            } else if ("checkout.session.expired".equals(type) || "checkout.session.async_payment_failed".equals(type)) {
                payment.markFailed();
            }
        });
        return true;
    }

    private StartedPayment start(PaymentKind kind, String reference, BigDecimal amount, String email,
                                 String description, String language) {
        String publicId = UUID.randomUUID().toString();
        Payment payment = payments.save(new Payment(publicId, kind, reference, amount, email, gateway.name()));
        String returnUrl = shopUrl + "/" + ("en".equals(language) ? "en" : "pl") + "/pay/" + publicId;
        PaymentGateway.Checkout checkout = gateway.start(payment, description, returnUrl);
        payment.attachProviderReference(checkout.providerReference());
        return new StartedPayment(publicId, checkout.redirectUrl());
    }

    private void confirm(Payment payment, BigDecimal amount) {
        if (!payment.markPaid(amount, clock)) {
            return;
        }
        if (payment.getKind() == PaymentKind.ORDER) {
            orders.findByNumberAndDeletedAtIsNull(payment.getReference())
                    .filter(order -> order.getStatus() == OrderStatus.NEW)
                    .ifPresent(order -> {
                        order.changeStatus(OrderStatus.PAID, PAID_BY);
                        notifications.orderStatusChanged(order);
                    });
        } else {
            printRequests.findByNumber(payment.getReference()).ifPresent(request -> {
                request.markPaid(clock);
                notifications.printPaid(request);
            });
        }
    }

    private JsonNode parse(String payload) {
        try {
            return objectMapper.readTree(payload);
        } catch (IOException e) {
            throw new InvalidOperationException("Nieprawidłowe powiadomienie o płatności");
        }
    }

    /** Dokąd skierować klienta i po czym rozpoznać płatność po powrocie. */
    public record StartedPayment(String publicId, String redirectUrl) {
    }
}
