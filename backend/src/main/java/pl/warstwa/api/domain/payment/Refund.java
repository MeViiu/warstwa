package pl.warstwa.api.domain.payment;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import pl.warstwa.api.domain.common.BaseEntity;
import pl.warstwa.api.domain.common.InvalidOperationException;

import java.math.BigDecimal;

/** Zwrot pieniędzy klientowi: kto, kiedy (createdAt), ile i dlaczego. Wpisów się nie zmienia ani nie usuwa. */
@Entity
@Table(name = "refunds", schema = "sprzedaz")
public class Refund extends BaseEntity {

    public static final int MAX_REASON = 300;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private PaymentKind kind;

    /** Numer zamówienia (W-...) albo zlecenia druku (D-...). */
    @Column(nullable = false, length = 20)
    private String reference;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal amount;

    @Column(nullable = false, length = MAX_REASON)
    private String reason;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private RefundMethod method;

    /** Identyfikator zwrotu u operatora (np. re_... w Stripe); null przy zwrocie ręcznym. */
    @Column(length = 120)
    private String providerReference;

    /** Czy razem ze zwrotem anulowano zamówienie. */
    @Column(nullable = false)
    private boolean cancelled;

    @Column(nullable = false, length = 60)
    private String createdBy;

    protected Refund() {
    }

    public Refund(PaymentKind kind, String reference, BigDecimal amount, String reason, RefundMethod method,
                  String providerReference, boolean cancelled, String createdBy) {
        if (amount == null || amount.signum() <= 0) {
            throw new InvalidOperationException("Kwota zwrotu musi być większa od zera");
        }
        this.kind = kind;
        this.reference = reference;
        this.amount = amount;
        this.reason = checkedReason(reason);
        this.method = method;
        this.providerReference = providerReference;
        this.cancelled = cancelled;
        this.createdBy = createdBy;
    }

    /** Powód trafia do maila klienta i do raportu, więc musi być podany i niezbyt długi. */
    public static String checkedReason(String reason) {
        if (reason == null || reason.isBlank()) {
            throw new InvalidOperationException("Podaj powód zwrotu");
        }
        String trimmed = reason.strip();
        if (trimmed.length() > MAX_REASON) {
            throw new InvalidOperationException("Powód zwrotu może mieć najwyżej " + MAX_REASON + " znaków");
        }
        return trimmed;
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

    public String getReason() {
        return reason;
    }

    public RefundMethod getMethod() {
        return method;
    }

    public String getProviderReference() {
        return providerReference;
    }

    public boolean isCancelled() {
        return cancelled;
    }

    public String getCreatedBy() {
        return createdBy;
    }
}
