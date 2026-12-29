package pl.warstwa.desktop.api.dto;

import org.junit.jupiter.api.Test;
import pl.warstwa.desktop.api.dto.ManagementDtos.AmsSlot;
import pl.warstwa.desktop.api.dto.ManagementDtos.Day;
import pl.warstwa.desktop.api.dto.ManagementDtos.PrinterStatus;
import pl.warstwa.desktop.api.dto.ManagementDtos.PurchaseLine;
import pl.warstwa.desktop.api.dto.ManagementDtos.PurchaseOrder;
import pl.warstwa.desktop.api.dto.ManagementDtos.Recipe;
import pl.warstwa.desktop.api.dto.ManagementDtos.RecipeItem;
import pl.warstwa.desktop.api.dto.ManagementDtos.SalesReport;
import pl.warstwa.desktop.api.dto.StaffDtos.Alert;
import pl.warstwa.desktop.api.dto.StaffDtos.Dashboard;
import pl.warstwa.desktop.api.dto.StaffDtos.Material;
import pl.warstwa.desktop.api.dto.StaffDtos.Order;
import pl.warstwa.desktop.api.dto.StaffDtos.OrderItem;
import pl.warstwa.desktop.api.dto.StaffDtos.PlateInfo;
import pl.warstwa.desktop.api.dto.StaffDtos.PrintRequest;
import pl.warstwa.desktop.api.dto.StaffDtos.Product;
import pl.warstwa.desktop.api.dto.StaffDtos.Refund;
import pl.warstwa.desktop.api.dto.StaffDtos.StatusChange;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/** Metody pomocnicze danych z serwera: brakujące listy, napisy klientów, płyty, płatności. */
class DtosTest {

    private static final Instant NOW = Instant.parse("2026-11-13T10:00:00Z");

    private static PrintRequest print(Integer plate, List<PlateInfo> plates, Instant paidAt, String language) {
        return new PrintRequest(1, "D-1", "NEW", NOW, "Jan", "jan@example.com", null, "PICKUP", null, null, null,
                "p.3mf", BigDecimal.ONE, 1, 1, 1, 12, "PLA", "STANDARD", 20, 1, null, 100, 1, null, BigDecimal.ZERO,
                BigDecimal.TEN, null, null, null, paidAt, null, null, null, null, language, plate, null, 3, plates);
    }

    @Test
    void printRequestPlatesPaymentAndLanguage() {
        List<PlateInfo> plates = List.of(new PlateInfo(1, "A", 1, true), new PlateInfo(2, "B", 2, false));

        PrintRequest whole = print(null, plates, null, "PL");
        assertThat(whole.singlePlate()).isFalse();
        assertThat(whole.platesToPrint()).containsExactlyElementsOf(plates);
        assertThat(whole.paid()).isFalse();
        assertThat(whole.inEnglish()).isFalse();

        PrintRequest second = print(2, plates, NOW, "EN");
        assertThat(second.singlePlate()).isTrue();
        assertThat(second.platesToPrint()).extracting(PlateInfo::number).containsExactly(2);
        assertThat(second.paid()).isTrue();
        assertThat(second.inEnglish()).isTrue();

        PrintRequest noPlates = print(1, null, null, null);
        assertThat(noPlates.safePlates()).isEmpty();
        assertThat(noPlates.platesToPrint()).isEmpty();
    }

    @Test
    void ordersWithPersonalizationAndHistory() {
        OrderItem keyring = new OrderItem(1L, "Brelok", 3, new BigDecimal("12.50"), "Zoë");
        OrderItem plain = new OrderItem(2L, "Doniczka", 1, BigDecimal.TEN, null);
        OrderItem blank = new OrderItem(3L, "Lampa", 1, BigDecimal.TEN, "  ");
        assertThat(keyring.hasPersonalization()).isTrue();
        assertThat(plain.hasPersonalization()).isFalse();
        assertThat(blank.hasPersonalization()).isFalse();
        assertThat(keyring.lineTotal()).isEqualByComparingTo("37.50");

        Order order = new Order(9, "W-1", "Zoë", "z@example.com", "PAID", List.of(keyring, plain), BigDecimal.TEN,
                null, null, null, null, "EN", NOW, List.of(new StatusChange("NEW", "PAID", "sklep", NOW)));
        assertThat(order.safeItems()).hasSize(2);
        assertThat(order.safeHistory()).hasSize(1);
        assertThat(order.inEnglish()).isTrue();

        Order empty = new Order(9, "W-1", "Zoë", null, "NEW", null, BigDecimal.TEN, null, null, null, null, "PL",
                NOW, null);
        assertThat(empty.safeItems()).isEmpty();
        assertThat(empty.safeHistory()).isEmpty();
        assertThat(empty.inEnglish()).isFalse();
    }

    @Test
    void inventoryAndRefunds() {
        assertThat(product(12).personalized()).isTrue();
        assertThat(product(1).personalized()).isTrue();
        assertThat(product(0).personalized()).isFalse();
        assertThat(product(null).personalized()).isFalse();
        assertThat(product(null).safeImageIds()).isEmpty();
        assertThat(new Product(1, "S", "N", null, BigDecimal.ONE, BigDecimal.ONE, BigDecimal.ONE, false, null, null,
                null, null, null, null, null, false, null, null, null, null, false, null, List.of(4L), null)
                .safeImageIds()).containsExactly(4L);

        assertThat(material("FILAMENT").filament()).isTrue();
        assertThat(material("ACCESSORY").filament()).isFalse();

        assertThat(new Refund(1, "R", BigDecimal.ONE, "x", "ONLINE", false, "k", NOW).online()).isTrue();
        assertThat(new Refund(1, "R", BigDecimal.ONE, "x", "MANUAL", false, "k", NOW).online()).isFalse();
    }

    @Test
    void missingListsBecomeEmpty() {
        assertThat(new Dashboard(null, null, null, null, null, null).safeAlerts()).isEmpty();
        assertThat(new Dashboard(null, null, null, null, null, List.of(new Alert("INFO", "X", "m"))).safeAlerts())
                .hasSize(1);
        assertThat(new SalesReport(null, null, null, null, null, null, null).safeDays()).isEmpty();
        assertThat(new SalesReport(null, null, null, List.of(new Day(LocalDate.MIN, null, null, null)), null, null,
                null).safeDays()).hasSize(1);
        assertThat(new Day(LocalDate.MIN, null, null, null).income()).isEqualByComparingTo("0");
        assertThat(new Day(LocalDate.MIN, BigDecimal.ONE, new BigDecimal("2"), null).income()).isEqualByComparingTo("3");
        assertThat(order(null).safeLines()).isEmpty();
        assertThat(order(List.of(new PurchaseLine(1L, "PLA", BigDecimal.ONE, "g", null, null))).safeLines()).hasSize(1);
        assertThat(new Recipe(1, 1L, "X", null, 0, "Y").safeItems()).isEmpty();
        assertThat(new Recipe(1, 1L, "X", List.of(new RecipeItem(1L, "PLA", BigDecimal.ONE, "g", BigDecimal.ONE, 1)),
                1, "Y").safeItems()).hasSize(1);
        assertThat(printer(null).safeAms()).isEmpty();
        assertThat(printer(List.of(new AmsSlot(0, 0, "PLA", "#FFFFFF", 50, true, false, null, null))).safeAms())
                .hasSize(1);
    }

    private static Product product(Integer maxLength) {
        return new Product(1, "S", "N", null, BigDecimal.ONE, BigDecimal.ONE, BigDecimal.ONE, false, null, null, null,
                null, null, null, null, false, null, null, null, maxLength, false, null, null, null);
    }

    private static Material material(String kind) {
        return new Material(1, kind, "M", BigDecimal.ONE, BigDecimal.ONE, "g", false, null, null, null, null, null,
                null, null);
    }

    private static PurchaseOrder order(List<PurchaseLine> lines) {
        return new PurchaseOrder(1, "Z-1", 1L, "D", null, "DRAFT", lines, null, NOW, null, null, null);
    }

    private static PrinterStatus printer(List<AmsSlot> ams) {
        return new PrinterStatus(new ManagementDtos.Printer(1, "P", "X1"), "IDLE", null, 0, 0, 0, 0, 20, 20, ams, NOW);
    }
}
