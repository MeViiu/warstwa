package pl.warstwa.desktop.ui.format;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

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

    @Test
    void statusTransitionsMatchTheServer() {
        assertThat(PrintStatus.NEW.next()).containsExactly(PrintStatus.ACCEPTED, PrintStatus.REJECTED, PrintStatus.CANCELLED);
        assertThat(PrintStatus.PRINTING.next()).containsExactly(PrintStatus.SHIPPED, PrintStatus.CANCELLED);
        assertThat(PrintStatus.SHIPPED.open()).isFalse();
        assertThat(PrintStatus.ACCEPTED.open()).isTrue();
        assertThat(PrintStatus.REJECTED.needsNote()).isTrue();
        assertThat(PrintStatus.CANCELLED.needsNote()).isFalse();
        assertThat(PrintStatus.of("cokolwiek")).isEqualTo(PrintStatus.NEW);
        assertThat(OrderStatus.PAID.next()).containsExactly(OrderStatus.IN_PRODUCTION, OrderStatus.SHIPPED, OrderStatus.CANCELLED);
        assertThat(OrderStatus.CANCELLED.open()).isFalse();
        assertThat(OrderStatus.of("IN_PRODUCTION").label()).isEqualTo("W produkcji");
    }

    @Test
    void bambuStudioLinkEncodesTheFileAddress() {
        assertThat(BambuStudio.openLink("http://localhost:8080/api/v1/public/model-links/a.b/D-1-projekt%20x.3mf"))
                .isEqualTo("bambustudio://open?file=http%3A%2F%2Flocalhost%3A8080%2Fapi%2Fv1%2Fpublic%2Fmodel-links"
                        + "%2Fa.b%2FD-1-projekt%2520x.3mf");
        assertThatThrownBy(() -> BambuStudio.openLink("file:///C:/Windows/system32/calc.exe"))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> BambuStudio.openLink("http:///bez-hosta")).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void plateLabelsForTheOperator() {
        assertThat(BambuStudio.plateLabel(2, "Obudowa", 3)).isEqualTo("Płyta 2: Obudowa (z 3 w projekcie)");
        assertThat(BambuStudio.plateLabel(1, null, 2)).isEqualTo("Płyta 1 (z 2 w projekcie)");
        assertThat(BambuStudio.plateLabel(1, " ", 1)).isEqualTo("Płyta 1");
        assertThat(BambuStudio.plateLabel(null, null, 3)).isEqualTo("Wszystkie płyty (3)");
        assertThat(BambuStudio.plateLabel(null, null, 0)).isEqualTo("Cały plik");
    }
}
