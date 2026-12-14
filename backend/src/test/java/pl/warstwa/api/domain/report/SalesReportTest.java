package pl.warstwa.api.domain.report;

import org.junit.jupiter.api.Test;
import pl.warstwa.api.domain.common.InvalidOperationException;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Liczenie raportu sprzedaży, okres raportu i eksport CSV. */
class SalesReportTest {

    private static final SalesPeriod NOVEMBER_WEEK = new SalesPeriod(LocalDate.of(2026, 11, 1), LocalDate.of(2026, 11, 7));

    private static Sale shop(String at, String number, String amount, String discount, String code, boolean online,
                             Sale.SoldItem... items) {
        return new Sale(Instant.parse(at), SaleChannel.SHOP, number, "Anna", new BigDecimal(amount),
                discount == null ? null : new BigDecimal(discount), code, online, List.of(items));
    }

    private static Sale.SoldItem item(String name, int quantity, String value) {
        return new Sale.SoldItem(name, quantity, new BigDecimal(value));
    }

    private static final List<Sale> SALES = List.of(
            shop("2026-11-02T09:00:00Z", "W-1", "60.00", null, null, true, item("Doniczka", 2, "60.00")),
            shop("2026-11-02T23:30:00Z", "W-2", "36.00", "4.00", "LATO", false, item("Brelok", 4, "40.00")),
            shop("2026-11-05T10:00:00Z", "W-3", "27.00", "3.00", "LATO", true, item("Doniczka", 1, "30.00")),
            new Sale(Instant.parse("2026-11-06T12:00:00Z"), SaleChannel.PRINT, "D-1", "Ewa", new BigDecimal("50.00"),
                    null, null, true, List.of(item("Druk z pliku (PLA)", 2, "40.00"))));

    private static final List<RefundEntry> REFUNDS = List.of(
            new RefundEntry(Instant.parse("2026-11-06T15:00:00Z"), "W-1", new BigDecimal("20.00"), "Rysa", true),
            new RefundEntry(Instant.parse("2026-12-01T15:00:00Z"), "W-9", new BigDecimal("5.00"), "Poza okresem", false));

    @Test
    void totalsSumPaymentsByChannelAndSubtractRefunds() {
        SalesReport.Totals totals = SalesReport.of(NOVEMBER_WEEK, SALES, REFUNDS.subList(0, 1)).totals();

        assertThat(totals.shop()).isEqualByComparingTo("123.00");
        assertThat(totals.print()).isEqualByComparingTo("50.00");
        assertThat(totals.gross()).isEqualByComparingTo("173.00");
        assertThat(totals.refunds()).isEqualByComparingTo("20.00");
        assertThat(totals.net()).isEqualByComparingTo("153.00");
        assertThat(totals.shopCount()).isEqualTo(3);
        assertThat(totals.printCount()).isEqualTo(1);
        assertThat(totals.refundCount()).isEqualTo(1);
        assertThat(totals.average()).isEqualByComparingTo("43.25");
        assertThat(totals.discounts()).isEqualByComparingTo("7.00");
    }

    @Test
    void emptyPeriodHasZerosAndEveryDayOnChart() {
        SalesReport report = SalesReport.of(NOVEMBER_WEEK, List.of(), List.of());

        assertThat(report.totals().average()).isZero();
        assertThat(report.days()).hasSize(7).allSatisfy(day -> assertThat(day.shop()).isZero());
        assertThat(report.methods()).isEmpty();
        assertThat(report.from()).isEqualTo(NOVEMBER_WEEK.from());
    }

    @Test
    void daysFollowPolishTimeAndIgnoreEntriesOutsidePeriod() {
        List<SalesReport.Day> days = SalesReport.of(NOVEMBER_WEEK, SALES, REFUNDS).days();

        // 23:30 UTC 2 listopada to już 3 listopada w Polsce.
        assertThat(days.get(1).shop()).isEqualByComparingTo("60.00");
        assertThat(days.get(2).shop()).isEqualByComparingTo("36.00");
        assertThat(days.get(5).print()).isEqualByComparingTo("50.00");
        assertThat(days.get(5).refunds()).isEqualByComparingTo("20.00");
        assertThat(days.get(6).date()).isEqualTo(LocalDate.of(2026, 11, 7));
    }

    @Test
    void topProductsSumQuantityAndValueSortedByValue() {
        List<SalesReport.ProductLine> top = SalesReport.of(NOVEMBER_WEEK, SALES, List.of()).topProducts();

        assertThat(top).extracting(SalesReport.ProductLine::name)
                .containsExactly("Doniczka", "Brelok", "Druk z pliku (PLA)");
        assertThat(top.get(0).quantity()).isEqualTo(3);
        assertThat(top.get(0).value()).isEqualByComparingTo("90.00");
    }

    @Test
    void topProductsAreLimitedToTen() {
        List<Sale> many = java.util.stream.IntStream.range(0, 12)
                .mapToObj(i -> shop("2026-11-02T09:00:00Z", "W-" + i, "1.00", null, null, true,
                        item("P" + (char) ('a' + i), 1, "1.00")))
                .toList();

        assertThat(SalesReport.of(NOVEMBER_WEEK, many, List.of()).topProducts()).hasSize(SalesReport.TOP_PRODUCTS);
    }

    @Test
    void discountCodesShowUsesCostAndRevenue() {
        List<SalesReport.CodeLine> codes = SalesReport.of(NOVEMBER_WEEK, SALES, List.of()).discountCodes();

        assertThat(codes).singleElement().satisfies(code -> {
            assertThat(code.code()).isEqualTo("LATO");
            assertThat(code.uses()).isEqualTo(2);
            assertThat(code.discount()).isEqualByComparingTo("7.00");
            assertThat(code.revenue()).isEqualByComparingTo("63.00");
        });
    }

    @Test
    void methodsSplitOnlineAndManual() {
        List<SalesReport.MethodLine> methods = SalesReport.of(NOVEMBER_WEEK, SALES, REFUNDS).methods();

        assertThat(methods).hasSize(2);
        assertThat(methods.get(0).online()).isTrue();
        assertThat(methods.get(0).payments()).isEqualTo(3);
        assertThat(methods.get(0).paid()).isEqualByComparingTo("137.00");
        assertThat(methods.get(0).refunded()).isEqualByComparingTo("20.00");
        assertThat(methods.get(1).payments()).isEqualTo(1);
        assertThat(methods.get(1).refunds()).isEqualTo(1);
    }

    @Test
    void periodIsWholePolishDaysUpToAYear() {
        assertThat(NOVEMBER_WEEK.days()).isEqualTo(7);
        assertThat(NOVEMBER_WEEK.start()).isEqualTo(Instant.parse("2026-10-31T23:00:00Z"));
        assertThat(NOVEMBER_WEEK.end()).isEqualTo(Instant.parse("2026-11-07T23:00:00Z"));
        assertThat(new SalesPeriod(LocalDate.of(2024, 1, 1), LocalDate.of(2024, 12, 31)).days()).isEqualTo(366);

        assertThatThrownBy(() -> new SalesPeriod(LocalDate.of(2024, 1, 1), LocalDate.of(2025, 1, 1)))
                .hasMessageContaining("366");
        assertThatThrownBy(() -> new SalesPeriod(LocalDate.of(2026, 2, 2), LocalDate.of(2026, 2, 1)))
                .isInstanceOf(InvalidOperationException.class);
        assertThatThrownBy(() -> new SalesPeriod(null, LocalDate.of(2026, 2, 1)))
                .isInstanceOf(InvalidOperationException.class);
        assertThatThrownBy(() -> new SalesPeriod(LocalDate.of(2026, 2, 1), null))
                .isInstanceOf(InvalidOperationException.class);
    }

    @Test
    void csvListsPaymentsAndRefundsInTimeOrderForPolishExcel() {
        String csv = SalesCsv.write(SALES.subList(0, 2), REFUNDS.subList(0, 1));

        assertThat(csv.split("\r\n")).containsExactly(
                "﻿" + SalesCsv.HEADER,
                "2026-11-02 10:00;Zamówienie;W-1;Anna;60,00;;;online;",
                "2026-11-03 00:30;Zamówienie;W-2;Anna;36,00;4,00;LATO;ręcznie;",
                "2026-11-06 16:00;Zwrot;W-1;;-20,00;;;online;Rysa");
    }

    @Test
    void csvCellsCannotBecomeFormulasOrBreakColumns() {
        assertThat(SalesCsv.text("=SUM(A1)")).isEqualTo("'=SUM(A1)");
        assertThat(SalesCsv.text("+48 123")).isEqualTo("'+48 123");
        assertThat(SalesCsv.text("-1")).isEqualTo("'-1");
        assertThat(SalesCsv.text("@cmd")).isEqualTo("'@cmd");
        assertThat(SalesCsv.text("\tx")).isEqualTo("'\tx");
        assertThat(SalesCsv.text("a;b")).isEqualTo("\"a;b\"");
        assertThat(SalesCsv.text("say \"hi\"")).isEqualTo("\"say \"\"hi\"\"\"");
        assertThat(SalesCsv.text("dwie\r\nlinie")).isEqualTo("dwie linie");
        assertThat(SalesCsv.text("Anna")).isEqualTo("Anna");
        assertThat(SalesCsv.text("")).isEmpty();
        assertThat(SalesCsv.text(null)).isEmpty();
        assertThat(SalesCsv.money(new BigDecimal("1.5"))).isEqualTo("1,50");
        assertThat(SalesCsv.money(null)).isEmpty();
    }
}
