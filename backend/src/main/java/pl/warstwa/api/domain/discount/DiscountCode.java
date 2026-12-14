package pl.warstwa.api.domain.discount;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import pl.warstwa.api.domain.common.SoftDeletableEntity;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;

/**
 * Kod rabatowy. Rabat liczony jest od wartości towaru (bez dostawy) i nigdy nie przekracza 90% tej wartości,
 * więc zamówienie zawsze ma coś do zapłaty.
 */
@Entity
@Table(name = "discount_codes", schema = "sprzedaz")
public class DiscountCode extends SoftDeletableEntity {

    static final BigDecimal MAX_SHARE = new BigDecimal("0.90");
    private static final BigDecimal HUNDRED = BigDecimal.valueOf(100);

    @Column(nullable = false, unique = true, length = 30)
    private String code;

    @Column(length = 120)
    private String description;

    @Enumerated(EnumType.STRING)
    @Column(name = "discount_type", nullable = false, length = 10)
    private DiscountType type;

    /** Nazwa kolumny inna niż „value”, bo to słowo zarezerwowane w SQL. */
    @Column(name = "discount_value", nullable = false, precision = 10, scale = 2)
    private BigDecimal value;

    @Enumerated(EnumType.STRING)
    @Column(name = "discount_scope", nullable = false, length = 10)
    private DiscountScope scope;

    @Column(precision = 10, scale = 2)
    private BigDecimal minOrderValue;

    private Integer maxUses;

    @Column(nullable = false)
    private int usedCount;

    private LocalDate validFrom;
    private LocalDate validUntil;

    @Column(nullable = false)
    private boolean active;

    protected DiscountCode() {
    }

    public DiscountCode(DiscountTerms terms) {
        apply(terms);
    }

    public final void apply(DiscountTerms terms) {
        code = terms.code();
        description = terms.description();
        type = terms.type();
        value = terms.value();
        scope = terms.scope();
        minOrderValue = terms.minOrderValue();
        maxUses = terms.maxUses();
        validFrom = terms.validFrom();
        validUntil = terms.validUntil();
        active = terms.active();
    }

    public DiscountTerms terms() {
        return new DiscountTerms(code, description, type, value, scope, minOrderValue, maxUses, validFrom, validUntil,
                active);
    }

    /**
     * Rabat dla towaru o podanej wartości albo wyjątek z powodem, dla którego kodu nie można użyć.
     * Sprawdza wszystko poza tym, czy kod nie leży w koszu (to robi serwis).
     */
    public BigDecimal discountFor(BigDecimal goodsValue, DiscountScope where, LocalDate today) {
        if (!active) {
            throw new DiscountRejectedException("Ten kod rabatowy jest nieaktywny");
        }
        if (!scope.covers(where)) {
            throw new DiscountRejectedException(where == DiscountScope.PRINT
                    ? "Ten kod nie dotyczy druku z pliku" : "Ten kod dotyczy tylko druku z pliku");
        }
        if (validFrom != null && today.isBefore(validFrom)) {
            throw new DiscountRejectedException("Ten kod będzie ważny od " + validFrom);
        }
        if (validUntil != null && today.isAfter(validUntil)) {
            throw new DiscountRejectedException("Ten kod wygasł");
        }
        if (maxUses != null && usedCount >= maxUses) {
            throw new DiscountRejectedException("Limit użyć tego kodu został wyczerpany");
        }
        if (minOrderValue != null && goodsValue.compareTo(minOrderValue) < 0) {
            throw new DiscountRejectedException("Kod działa od wartości zamówienia " + minOrderValue.toPlainString() + " zł");
        }
        BigDecimal discount = type == DiscountType.PERCENT
                ? goodsValue.multiply(value).divide(HUNDRED, 2, RoundingMode.HALF_UP)
                : value;
        BigDecimal cap = goodsValue.multiply(MAX_SHARE).setScale(2, RoundingMode.DOWN);
        return discount.min(cap).setScale(2, RoundingMode.HALF_UP);
    }

    /** Zapisuje użycie przy złożonym zamówieniu. Limit sprawdza też {@link #discountFor}. */
    public void use() {
        if (maxUses != null && usedCount >= maxUses) {
            throw new DiscountRejectedException("Limit użyć tego kodu został wyczerpany");
        }
        usedCount++;
    }

    /** Anulowane zamówienie oddaje użycie kodu, więc klient (albo ktoś inny) może go użyć ponownie. */
    public void release() {
        if (usedCount > 0) {
            usedCount--;
        }
    }

    public String getCode() {
        return code;
    }

    public int getUsedCount() {
        return usedCount;
    }
}
