package pl.warstwa.desktop.ui.format;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;

class FormatsTest {

    @Test
    void polishFormats() {
        assertThat(Formats.money(new BigDecimal("1234.5"))).isEqualTo("1 234,50 zł");
        assertThat(Formats.money(null)).isEqualTo("–");
        assertThat(Formats.number(new BigDecimal("12.50"))).isEqualTo("12,5");
        assertThat(Formats.size(60, 20.04, 10)).isEqualTo("60,0 × 20,0 × 10,0 mm");
        assertThat(Formats.dateTime(Instant.parse("2026-11-07T13:05:00Z"))).isEqualTo("07.11.2026 14:05");
        assertThat(Formats.dateTime(Instant.parse("2026-07-07T13:05:00Z"))).isEqualTo("07.07.2026 15:05");
        assertThat(Formats.hours(new BigDecimal("5.89"))).isEqualTo("5 h 53 min");
        assertThat(Formats.hours(new BigDecimal("0.5"))).isEqualTo("30 min");
        assertThat(Formats.hours(new BigDecimal("1"))).isEqualTo("1 h 0 min");
        assertThat(Formats.text("  ")).isEqualTo("–");
        assertThat(Formats.text("x")).isEqualTo("x");
        assertThat(Formats.time(null)).isEqualTo("–");
    }

}
