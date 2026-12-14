package pl.warstwa.api.domain.discount;

import org.junit.jupiter.api.Test;
import pl.warstwa.api.domain.common.InvalidOperationException;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class DiscountCodeTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 11, 7);

    private static DiscountTerms terms(DiscountType type, String value, DiscountScope scope, String min, Integer maxUses,
                                       LocalDate from, LocalDate until, boolean active) {
        return new DiscountTerms(" lato-10 ", "Lato", type, new BigDecimal(value), scope,
                min == null ? null : new BigDecimal(min), maxUses, from, until, active);
    }

    private static DiscountCode percent(String value) {
        return new DiscountCode(terms(DiscountType.PERCENT, value, DiscountScope.ALL, null, null, null, null, true));
    }

    @Test
    void percentAndAmountDiscountsAreRoundedToGrosze() {
        assertThat(percent("10").discountFor(new BigDecimal("79.16"), DiscountScope.SHOP, TODAY)).isEqualByComparingTo("7.92");
        DiscountCode amount = new DiscountCode(terms(DiscountType.AMOUNT, "20", DiscountScope.ALL, null, null, null, null, true));
        assertThat(amount.discountFor(new BigDecimal("79.16"), DiscountScope.PRINT, TODAY)).isEqualByComparingTo("20.00");
        assertThat(amount.getCode()).isEqualTo("LATO-10");
    }

    @Test
    void discountNeverExceedsNinetyPercentOfGoods() {
        DiscountCode big = new DiscountCode(terms(DiscountType.AMOUNT, "500", DiscountScope.ALL, null, null, null, null, true));

        assertThat(big.discountFor(new BigDecimal("15.00"), DiscountScope.SHOP, TODAY)).isEqualByComparingTo("13.50");
        assertThatThrownBy(() -> percent("95")).hasMessageContaining("90%");
    }

    @Test
    void conditionsAreCheckedWithClearReasons() {
        DiscountCode shopOnly = new DiscountCode(terms(DiscountType.PERCENT, "10", DiscountScope.SHOP, "50", 1,
                TODAY.minusDays(1), TODAY.plusDays(1), true));

        assertThatThrownBy(() -> shopOnly.discountFor(BigDecimal.TEN, DiscountScope.PRINT, TODAY)).hasMessageContaining("druku");
        assertThatThrownBy(() -> shopOnly.discountFor(BigDecimal.TEN, DiscountScope.SHOP, TODAY)).hasMessageContaining("50");
        assertThatThrownBy(() -> shopOnly.discountFor(new BigDecimal("60"), DiscountScope.SHOP, TODAY.plusDays(2)))
                .hasMessageContaining("wygasł");
        assertThatThrownBy(() -> shopOnly.discountFor(new BigDecimal("60"), DiscountScope.SHOP, TODAY.minusDays(3)))
                .hasMessageContaining("ważny od");
        shopOnly.use();
        assertThatThrownBy(() -> shopOnly.discountFor(new BigDecimal("60"), DiscountScope.SHOP, TODAY))
                .hasMessageContaining("Limit");
        assertThatThrownBy(shopOnly::use).isInstanceOf(DiscountRejectedException.class);
        DiscountCode off = new DiscountCode(terms(DiscountType.PERCENT, "10", DiscountScope.ALL, null, null, null, null, false));
        assertThatThrownBy(() -> off.discountFor(BigDecimal.TEN, DiscountScope.SHOP, TODAY)).hasMessageContaining("nieaktywny");
    }

    @Test
    void termsAreValidated() {
        assertThatThrownBy(() -> new DiscountTerms("a b", null, DiscountType.PERCENT, BigDecimal.TEN, null, null, null,
                null, null, true)).isInstanceOf(InvalidOperationException.class).hasMessageContaining("Kod");
        assertThatThrownBy(() -> terms(DiscountType.AMOUNT, "0", null, null, null, null, null, true))
                .hasMessageContaining("większa od zera");
        assertThatThrownBy(() -> terms(DiscountType.AMOUNT, "5", null, null, 0, null, null, true)).hasMessageContaining("Limit");
        assertThatThrownBy(() -> terms(DiscountType.AMOUNT, "5", null, null, null, TODAY, TODAY.minusDays(1), true))
                .hasMessageContaining("wcześniejsza");
        assertThat(terms(DiscountType.AMOUNT, "5", null, null, null, null, null, true).scope()).isEqualTo(DiscountScope.ALL);
        assertThat(DiscountScope.ALL.covers(DiscountScope.PRINT)).isTrue();
        assertThat(DiscountScope.SHOP.covers(DiscountScope.PRINT)).isFalse();
    }
}
