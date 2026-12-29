package pl.warstwa.desktop.ui.format;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Nazwy, przyciski i plakietki statusów oraz odczyt statusu z tekstu serwera. */
class StatusesTest {

    @ParameterizedTest
    @EnumSource(PrintStatus.class)
    void everyPrintStatusIsReadBackAndLabelled(PrintStatus status) {
        assertThat(PrintStatus.of(status.name())).isEqualTo(status);
        assertThat(status.label()).isNotBlank();
        assertThat(status.action().isBlank()).isEqualTo(status == PrintStatus.NEW);
    }

    @ParameterizedTest
    @EnumSource(OrderStatus.class)
    void everyOrderStatusIsReadBackAndLabelled(OrderStatus status) {
        assertThat(OrderStatus.of(status.name())).isEqualTo(status);
        assertThat(status.label()).isNotBlank();
        assertThat(status.action().isBlank()).isEqualTo(status == OrderStatus.NEW);
    }

    @ParameterizedTest
    @EnumSource(PurchaseStatus.class)
    void everyPurchaseStatusIsReadBackAndLabelled(PurchaseStatus status) {
        assertThat(PurchaseStatus.of(status.name())).isEqualTo(status);
        assertThat(status.label()).isNotBlank();
        assertThat(status.action().isBlank()).isEqualTo(status == PurchaseStatus.DRAFT);
    }

    @Test
    void badgesMarkFinishedAndBrokenStates() {
        assertThat(PrintStatus.SHIPPED.badge()).isEqualTo("success");
        assertThat(PrintStatus.REJECTED.badge()).isEqualTo("error");
        assertThat(PrintStatus.ACCEPTED.badge()).isEmpty();
        assertThat(PrintStatus.NEW.badge()).isEqualTo("contrast");
        assertThat(OrderStatus.SHIPPED.badge()).isEqualTo("success");
        assertThat(OrderStatus.CANCELLED.badge()).isEqualTo("error");
        assertThat(OrderStatus.PAID.badge()).isEmpty();
        assertThat(PurchaseStatus.RECEIVED.badge()).isEqualTo("success");
        assertThat(PurchaseStatus.CANCELLED.badge()).isEqualTo("error");
        assertThat(PurchaseStatus.ORDERED.badge()).isEmpty();
        assertThat(PrintStatus.PRINTING.label()).isEqualTo("W druku");
        assertThat(PrintStatus.ACCEPTED.action()).isEqualTo("Przyjmij");
        assertThat(OrderStatus.PAID.action()).isEqualTo("Oznacz jako opłacone");
        assertThat(PurchaseStatus.ORDERED.action()).isEqualTo("Wyślij do dostawcy");
        assertThat(PurchaseStatus.DRAFT.label()).isEqualTo("Szkic");
        assertThat(OrderStatus.of(null)).isEqualTo(OrderStatus.NEW);
        assertThat(PrintStatus.of(null)).isEqualTo(PrintStatus.NEW);
    }

    @Test
    void labelsAndBambuLinks() {
        assertThat(Labels.of("OFFLINE")).isEqualTo("Brak łączności");
        assertThat(Labels.of("SHOP")).isEqualTo("Sklep");
        assertThat(Labels.isOneOf(Labels.FILAMENTS, "PETG")).isTrue();
        assertThat(Labels.isOneOf(Labels.FILAMENTS, "NYLON")).isFalse();
        assertThat(Labels.isOneOf(Labels.FILAMENTS, null)).isFalse();

        assertThat(BambuStudio.openLink("https://pracownia.lan/a.3mf")).startsWith("bambustudio://open?file=https%3A");
        assertThatThrownBy(() -> BambuStudio.openLink("ftp://pracownia.lan/a.3mf")).isInstanceOf(IllegalArgumentException.class);
        assertThat(BambuStudio.plateLabel(null, null, 1)).isEqualTo("Cały plik");
        assertThat(BambuStudio.plateLabel(null, null, 2)).isEqualTo("Wszystkie płyty (2)");
        assertThat(BambuStudio.plateLabel(3, "X", 1)).isEqualTo("Płyta 3: X");

        assertThat(Formats.hours(null)).isEqualTo("–");
        assertThat(Formats.number(new BigDecimal("1234.5"))).isEqualTo("1 234,5");
        assertThat(Formats.money(new BigDecimal("0.5"))).isEqualTo("0,50 zł");
    }
}
