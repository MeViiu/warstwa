package pl.warstwa.api.application.notification;

import org.springframework.context.support.ResourceBundleMessageSource;
import org.springframework.stereotype.Service;
import pl.warstwa.api.domain.common.CustomerLanguage;
import pl.warstwa.api.domain.inventory.Product;
import pl.warstwa.api.domain.notification.EmailMessage;
import pl.warstwa.api.domain.order.CustomerOrder;
import pl.warstwa.api.domain.order.OrderItem;
import pl.warstwa.api.domain.order.OrderStatus;
import pl.warstwa.api.domain.payment.Refund;
import pl.warstwa.api.domain.payment.RefundMethod;
import pl.warstwa.api.domain.payment.Refundable;
import pl.warstwa.api.domain.quote.PrintRequest;
import pl.warstwa.api.domain.quote.PrintRequestStatus;
import pl.warstwa.api.infrastructure.persistence.EmailMessageRepository;
import pl.warstwa.api.infrastructure.security.ShopProperties;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.Locale;
import java.util.Set;

/**
 * Maile do klientów w języku, w którym złożyli zamówienie (teksty w {@code mail/texts*.properties}).
 * Zwykły tekst (bez HTML), więc dane wpisane przez klienta nie mogą zmienić wyglądu wiadomości ani przemycić linków.
 * Wiadomości trafiają do skrzynki nadawczej.
 */
@Service
public class CustomerNotifications {

    private static final Set<OrderStatus> ORDER_NEWS =
            Set.of(OrderStatus.PAID, OrderStatus.IN_PRODUCTION, OrderStatus.SHIPPED, OrderStatus.CANCELLED);
    private static final Set<PrintRequestStatus> PRINT_NEWS = Set.of(PrintRequestStatus.ACCEPTED,
            PrintRequestStatus.PRINTING, PrintRequestStatus.SHIPPED, PrintRequestStatus.REJECTED,
            PrintRequestStatus.CANCELLED);

    private final EmailMessageRepository outbox;
    private final String shopUrl;
    private final ResourceBundleMessageSource texts = new ResourceBundleMessageSource();

    public CustomerNotifications(EmailMessageRepository outbox, ShopProperties shop) {
        this.outbox = outbox;
        this.shopUrl = shop.publicUrl() == null ? "" : shop.publicUrl().replaceAll("/+$", "");
        texts.setBasename("mail/texts");
        texts.setDefaultEncoding("UTF-8");
        texts.setFallbackToSystemLocale(false);
        // Każdy tekst przez MessageFormat, żeby apostrofy ('') działały tak samo z argumentami i bez nich.
        texts.setAlwaysUseMessageFormat(true);
    }

    public void orderPlaced(CustomerOrder order) {
        if (order.getCustomerEmail() == null) {
            return;
        }
        Mail mail = new Mail(order.getLanguage());
        StringBuilder lines = new StringBuilder();
        for (OrderItem item : order.getItems()) {
            lines.append(mail.text("order.placed.line", item.getQuantity(), mail.productName(item.getProduct()),
                    mail.money(item.getUnitPrice()))).append('\n');
            if (item.getPersonalization() != null) {
                lines.append(mail.text("order.placed.personalization", item.getPersonalization())).append('\n');
            }
        }
        String discount = order.getDiscountAmount() == null ? ""
                : mail.text("order.placed.discount", order.getDiscountCode(), mail.money(order.getDiscountAmount())) + "\n";
        queue(order.getCustomerEmail(), mail.text("order.placed.subject", order.getNumber()),
                mail.greeting(order.getCustomerName()) + mail.text("order.placed.intro", order.getNumber()) + "\n\n" + lines + discount
                        + "\n" + mail.text("order.placed.total", mail.money(order.total())) + "\n\n"
                        + mail.text("order.placed.next") + mail.signature());
    }

    public void orderStatusChanged(CustomerOrder order) {
        if (!ORDER_NEWS.contains(order.getStatus()) || order.getCustomerEmail() == null) {
            return;
        }
        Mail mail = new Mail(order.getLanguage());
        queue(order.getCustomerEmail(), mail.text("order.status.subject", order.getNumber()),
                mail.greeting(order.getCustomerName()) + mail.text("order.status." + order.getStatus()) + mail.signature());
    }

    public void printOrdered(PrintRequest request) {
        Mail mail = new Mail(request.getLanguage());
        String discount = request.getDiscountAmount() == null ? ""
                : mail.text("print.ordered.discount", request.getDiscountCode(), mail.money(request.getDiscountAmount()));
        queue(request.getCustomerEmail(), mail.text("print.ordered.subject", request.getNumber()),
                mail.greeting(request.getCustomerName()) + mail.text("print.ordered.body", request.getFileName(),
                        mail.money(request.getQuote().price()), discount, mail.money(request.getShippingPrice()),
                        mail.money(request.total())) + "\n\n" + tracking(mail, request) + mail.signature());
    }

    public void printStatusChanged(PrintRequest request) {
        if (!PRINT_NEWS.contains(request.getStatus())) {
            return;
        }
        Mail mail = new Mail(request.getLanguage());
        String note = request.getStaffNote() == null ? "" : "\n\n" + mail.text("print.status.note", request.getStaffNote());
        queue(request.getCustomerEmail(), mail.text("print.status.subject", request.getNumber(),
                        mail.text("print.status.name." + request.getStatus())),
                mail.greeting(request.getCustomerName()) + mail.text("print.status." + request.getStatus()) + note + "\n\n"
                        + tracking(mail, request) + mail.signature());
    }

    public void printPaid(PrintRequest request) {
        Mail mail = new Mail(request.getLanguage());
        queue(request.getCustomerEmail(), mail.text("print.paid.subject", request.getNumber()),
                mail.greeting(request.getCustomerName()) + mail.text("print.paid.body", mail.money(request.total()), request.getNumber())
                        + "\n\n" + tracking(mail, request) + mail.signature());
    }

    /** Jeden mail o zwrocie (i ewentualnym anulowaniu), zamiast dwóch osobnych. */
    public void refunded(Refundable target, Refund refund) {
        if (target.getCustomerEmail() == null) {
            return;
        }
        Mail mail = new Mail(target.getLanguage());
        String amount = mail.money(refund.getAmount());
        queue(target.getCustomerEmail(), mail.text("refund.subject", target.getNumber(), amount),
                mail.greeting(target.getCustomerName())
                        + mail.text(refund.isCancelled() ? "refund.cancelled" : "refund.partial", target.getNumber(), amount)
                        + "\n" + mail.text("refund.reason", refund.getReason()) + "\n\n"
                        + mail.text(refund.getMethod() == RefundMethod.ONLINE ? "refund.online" : "refund.manual")
                        + mail.signature());
    }

    private String tracking(Mail mail, PrintRequest request) {
        return mail.text("print.tracking", shopUrl + "/" + request.getLanguage().pathSegment() + "/track",
                request.getNumber(), request.getTrackingCode());
    }

    private void queue(String email, String subject, String body) {
        outbox.save(new EmailMessage(email, subject, body));
    }

    /** Jeden mail w jednym języku: teksty, kwoty i nazwy produktów. */
    private final class Mail {

        private final CustomerLanguage language;

        Mail(CustomerLanguage language) {
            this.language = language;
        }

        String text(String key, Object... args) {
            return texts.getMessage(key, args, language.locale());
        }

        String greeting(String customerName) {
            return text("greeting", customerName) + "\n\n";
        }

        String signature() {
            return "\n\n" + text("signature");
        }

        String productName(Product product) {
            return language == CustomerLanguage.EN && product.getNameEn() != null ? product.getNameEn() : product.getName();
        }

        /** Kwota jak w sklepie: „1 234,50 zł” po polsku, „PLN 1,234.50” po angielsku. */
        String money(BigDecimal amount) {
            BigDecimal value = amount == null ? BigDecimal.ZERO : amount.setScale(2, RoundingMode.HALF_UP);
            if (language == CustomerLanguage.EN) {
                return "PLN " + new DecimalFormat("#,##0.00", DecimalFormatSymbols.getInstance(Locale.UK)).format(value);
            }
            DecimalFormatSymbols polish = new DecimalFormatSymbols(Locale.ROOT);
            polish.setDecimalSeparator(',');
            polish.setGroupingSeparator(' ');
            return new DecimalFormat("#,##0.00", polish).format(value) + " zł";
        }
    }
}
