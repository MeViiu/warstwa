package pl.warstwa.api.domain.payment;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import pl.warstwa.api.domain.common.BaseEntity;
import pl.warstwa.api.domain.common.InvalidOperationException;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;

/**
 * Jedna próba zapłaty. Kwota pochodzi z serwera (zamówienia albo zlecenia), nigdy od klienta.
 * W adresach widać tylko losowy {@code publicId}, a nie kolejny numer z bazy.
 */
@Entity
@Table(name = "payments", schema = "sprzedaz")
public class Payment extends BaseEntity {

    @Column(nullable = false, unique = true, length = 40)
    private String publicId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private PaymentKind kind;

    /** Numer zamówienia (W-...) albo zlecenia druku (D-...). */
    @Column(nullable = false, length = 20)
    private String reference;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal amount;

    @Column(nullable = false, length = 160)
    private String customerEmail;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private PaymentStatus status = PaymentStatus.PENDING;

    /** Kto obsługuje płatność: SANDBOX (test na własnym komputerze) albo STRIPE. */
    @Column(nullable = false, length = 20)
    private String provider;

    /** Identyfikator po stronie operatora, np. sesja Stripe Checkout. */
    @Column(length = 120)
    private String providerReference;

    private Instant paidAt;

    /** Identyfikator samej wpłaty u operatora (w Stripe: payment_intent), potrzebny do zwrotu. */
    @Column(length = 120)
    private String providerPaymentId;

    /** Suma zwrotów; null, gdy nic nie zwrócono. */
    @Column(precision = 10, scale = 2)
    private BigDecimal refundedAmount;

    protected Payment() {
    }

    public Payment(String publicId, PaymentKind kind, String reference, BigDecimal amount, String customerEmail,
                   String provider) {
        if (amount == null || amount.signum() <= 0) {
            throw new InvalidOperationException("Kwota płatności musi być większa od zera");
        }
        this.publicId = publicId;
        this.kind = kind;
        this.reference = reference;
        this.amount = amount;
        this.customerEmail = customerEmail;
        this.provider = provider;
    }

    public void attachProviderReference(String reference) {
        providerReference = reference;
    }

    /**
     * Potwierdzenie od operatora. Powtórzone potwierdzenie niczego nie zmienia (operatorzy wysyłają je czasem
     * kilka razy), a zapłacona kwota musi zgadzać się z kwotą płatności.
     *
     * @return true, gdy płatność właśnie została opłacona (a nie była już wcześniej)
     */
    public boolean markPaid(BigDecimal paidAmount, Clock clock) {
        if (status == PaymentStatus.PAID) {
            return false;
        }
        if (paidAmount == null || paidAmount.compareTo(amount) != 0) {
            throw new InvalidOperationException("Kwota z potwierdzenia płatności nie zgadza się z zamówieniem");
        }
        status = PaymentStatus.PAID;
        paidAt = Instant.now(clock);
        return true;
    }

    public void attachProviderPayment(String id) {
        if (id != null && !id.isBlank()) {
            providerPaymentId = id;
        }
    }

    /** Zapisuje zwrot. Gdy wróciła cała kwota, płatność zmienia status na {@link PaymentStatus#REFUNDED}. */
    public void refund(BigDecimal value) {
        if (status != PaymentStatus.PAID) {
            throw new InvalidOperationException(status == PaymentStatus.REFUNDED
                    ? "Ta płatność została już w całości zwrócona" : "Zwrócić można tylko opłaconą płatność");
        }
        refundedAmount = RefundRule.add(amount, refundedAmount, value);
        if (refundedAmount.compareTo(amount) == 0) {
            status = PaymentStatus.REFUNDED;
        }
    }

    public void markFailed() {
        if (status == PaymentStatus.PENDING) {
            status = PaymentStatus.FAILED;
        }
    }

    public String getPublicId() {
        return publicId;
    }

    public PaymentKind getKind() {
        return kind;
    }

    public String getReference() {
        return reference;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public String getCustomerEmail() {
        return customerEmail;
    }

    public PaymentStatus getStatus() {
        return status;
    }

    public String getProvider() {
        return provider;
    }

    public String getProviderReference() {
        return providerReference;
    }

    public Instant getPaidAt() {
        return paidAt;
    }

    public String getProviderPaymentId() {
        return providerPaymentId;
    }

    public BigDecimal getRefundedAmount() {
        return refundedAmount == null ? BigDecimal.ZERO : refundedAmount;
    }
}
