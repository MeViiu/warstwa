package pl.warstwa.desktop.ui;

import org.junit.jupiter.api.Test;
import pl.warstwa.desktop.api.dto.ManagementDtos.Discount;
import pl.warstwa.desktop.api.dto.ManagementDtos.PurchaseLine;
import pl.warstwa.desktop.api.dto.ManagementDtos.PurchaseOrder;
import pl.warstwa.desktop.api.dto.ManagementDtos.Recipe;
import pl.warstwa.desktop.api.dto.ManagementDtos.RecipeItem;
import pl.warstwa.desktop.ui.format.Labels;
import pl.warstwa.desktop.ui.format.PurchaseStatus;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/** Zasady formularzy i opisy na ekranach, sprawdzane bez przeglądarki. */
class RulesTest {

    private static final LocalDate DAY = LocalDate.parse("2026-11-08");

    @Test
    void employeePasswordRules() {
        assertThat(EmployeesView.problem("anna", "Anna", "", true)).contains("Nowe konto potrzebuje hasła.");
        assertThat(EmployeesView.problem("anna", "Anna", "krotkie", true)).get().asString().contains("12");
        assertThat(EmployeesView.problem("anna", "Anna", "", false)).isEmpty();
        assertThat(EmployeesView.problem("anna", "Anna", "dokladnie12zn", false)).isEmpty();
        assertThat(EmployeesView.problem("anna", "Anna", "11znakow-ab", false)).isPresent();
        assertThat(EmployeesView.problem(" ", "Anna", "dokladnie12zn", true)).isPresent();
        assertThat(EmployeesView.problem("anna", null, "dokladnie12zn", true)).isPresent();
    }

    @Test
    void discountRulesAndLabels() {
        assertThat(DiscountsView.problem("", "PERCENT", BigDecimal.TEN, null, null)).isPresent();
        assertThat(DiscountsView.problem("A", "PERCENT", BigDecimal.ZERO, null, null)).isPresent();
        assertThat(DiscountsView.problem("A", "PERCENT", new BigDecimal("101"), null, null)).isPresent();
        assertThat(DiscountsView.problem("A", "PERCENT", new BigDecimal("100"), null, null)).isEmpty();
        assertThat(DiscountsView.problem("A", "AMOUNT", new BigDecimal("150"), null, null)).isEmpty();
        assertThat(DiscountsView.problem("A", "AMOUNT", BigDecimal.ONE, DAY, DAY.minusDays(1))).isPresent();
        assertThat(DiscountsView.problem("A", "AMOUNT", BigDecimal.ONE, DAY, DAY)).isEmpty();

        Discount percent = new Discount(1, "WIOSNA10", null, "PERCENT", BigDecimal.TEN, "SHOP", new BigDecimal("50"),
                100, 3, null, DAY, true, null);
        assertThat(DiscountsView.valueLabel(percent)).isEqualTo("10%");
        assertThat(DiscountsView.conditions(percent)).isEqualTo("Sklep · od 50,00 zł · do 2026-11-08");
        Discount amount = new Discount(2, "DRUK5", null, "AMOUNT", new BigDecimal("5"), "PRINT", null, null, 0,
                DAY, null, false, null);
        assertThat(DiscountsView.valueLabel(amount)).isEqualTo("5,00 zł");
        assertThat(DiscountsView.conditions(amount)).isEqualTo("Druk z pliku · od 2026-11-08");
    }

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

    @Test
    void reportPeriodAndBars() {
        assertThat(ReportsView.problem(null, DAY)).isNotNull();
        assertThat(ReportsView.problem(DAY, DAY.minusDays(1))).contains("wcześniejsza");
        assertThat(ReportsView.problem(DAY.minusDays(366), DAY)).isNull();
        assertThat(ReportsView.problem(DAY.minusDays(367), DAY)).contains("rok");
        assertThat(ReportsView.percent(new BigDecimal("50"), new BigDecimal("200"))).isEqualTo(25);
        assertThat(ReportsView.percent(BigDecimal.ONE, BigDecimal.ZERO)).isZero();
        assertThat(ReportsView.percent(null, BigDecimal.TEN)).isZero();
    }

    @Test
    void productionPurchasingAndPrinters() {
        Recipe recipe = new Recipe(1, 2L, "Doniczka", List.of(
                new RecipeItem(1L, "PLA biały", new BigDecimal("85"), "g", new BigDecimal("900"), 10),
                new RecipeItem(2L, "Podstawka", BigDecimal.ONE, "szt.", BigDecimal.TEN, 10)), 10, "PLA biały");
        assertThat(ProductionView.ingredients(recipe)).isEqualTo("85 g PLA biały, 1 szt. Podstawka");
        assertThat(ProductionView.problem(0, 10)).isPresent();
        assertThat(ProductionView.problem(11, 10)).get().asString().contains("10");
        assertThat(ProductionView.problem(10, 10)).isEmpty();

        PurchaseOrder order = new PurchaseOrder(1, "Z-1", 2L, "Filamenty.pl", null, "ORDERED",
                List.of(new PurchaseLine(1L, "PLA biały", new BigDecimal("2000"), "g", null, null)), null, null, null,
                null, null);
        assertThat(PurchasingView.lines(order)).isEqualTo("2 000 g PLA biały");
        assertThat(PurchaseStatus.of(order.status()).next()).containsExactly(PurchaseStatus.RECEIVED, PurchaseStatus.CANCELLED);
        assertThat(PurchaseStatus.DRAFT.next()).containsExactly(PurchaseStatus.ORDERED, PurchaseStatus.CANCELLED);
        assertThat(PurchaseStatus.RECEIVED.next()).isEmpty();
        assertThat(PurchaseStatus.of("?")).isEqualTo(PurchaseStatus.DRAFT);

        assertThat(PrintersView.color("#FF6600")).isEqualTo("#FF6600");
        assertThat(PrintersView.color("ff6600ff")).isEqualTo("#ff6600");
        assertThat(PrintersView.color("red;background:url(x)")).isNull();
        assertThat(PrintersView.color(null)).isNull();
        assertThat(PrintersView.remaining(59)).isEqualTo("59 min");
        assertThat(PrintersView.remaining(125)).isEqualTo("2 h 5 min");
    }

    @Test
    void labelsAndEmailStatuses() {
        assertThat(Labels.of("PLANTERS")).isEqualTo("Doniczki");
        assertThat(Labels.of("NIEZNANE")).isEqualTo("NIEZNANE");
        assertThat(Labels.of(null)).isEqualTo("–");
        assertThat(Labels.isOneOf(Labels.CATEGORIES, null)).isFalse();
        assertThat(Labels.isOneOf(Labels.CATEGORIES, "LAMPS")).isTrue();
        assertThat(EmailsView.status("FAILED")).isEqualTo("Błąd wysyłki");
        assertThat(EmailsView.status("SENT")).isEqualTo("Wysłany");
    }
}
