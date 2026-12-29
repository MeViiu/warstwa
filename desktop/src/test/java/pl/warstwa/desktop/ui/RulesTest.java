package pl.warstwa.desktop.ui;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;

/** Zasady formularzy i opisy na ekranach, sprawdzane bez przeglądarki. */
class RulesTest {

    private static final LocalDate DAY = LocalDate.parse("2026-11-08");

    @Test
    void refundRules() {
        BigDecimal refundable = new BigDecimal("46.00");
        assertThat(RefundDialog.problem(null, refundable, "x")).isPresent();
        assertThat(RefundDialog.problem(BigDecimal.ZERO, refundable, "x")).isPresent();
        assertThat(RefundDialog.problem(new BigDecimal("46.01"), refundable, "x")).get().asString().contains("46,00 zł");
        assertThat(RefundDialog.problem(new BigDecimal("46.00"), refundable, " ")).contains("Podaj powód zwrotu.");
        assertThat(RefundDialog.problem(new BigDecimal("1.005"), refundable, "x")).isPresent();
        assertThat(RefundDialog.problem(new BigDecimal("46.000"), refundable, "Brak koloru")).isEmpty();
    }

}
