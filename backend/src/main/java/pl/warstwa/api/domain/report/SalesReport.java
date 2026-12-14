package pl.warstwa.api.domain.report;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Raport sprzedaży „kasowy”: liczy pieniądze w dniu, w którym wpłynęły (opłacenie) albo wróciły (zwrot).
 * Dzięki temu anulowane i zwrócone zamówienie nie zawyża obrotu: wpłata i zwrot się znoszą.
 */
public record SalesReport(LocalDate from, LocalDate to, Totals totals, List<Day> days, List<ProductLine> topProducts,
                          List<CodeLine> discountCodes, List<MethodLine> methods) {

    static final int TOP_PRODUCTS = 10;

    public static SalesReport of(SalesPeriod period, List<Sale> sales, List<RefundEntry> refunds) {
        return new SalesReport(period.from(), period.to(), totals(sales, refunds), days(period, sales, refunds),
                topProducts(sales), discountCodes(sales), methods(sales, refunds));
    }

    /**
     * @param gross    wszystkie wpłaty
     * @param net      wpłaty minus zwroty
     * @param average  średnia wartość wpłaty
     * @param discounts suma udzielonych rabatów
     */
    public record Totals(BigDecimal gross, BigDecimal shop, BigDecimal print, BigDecimal refunds, BigDecimal net,
                         int shopCount, int printCount, int refundCount, BigDecimal average, BigDecimal discounts) {
    }

    public record Day(LocalDate date, BigDecimal shop, BigDecimal print, BigDecimal refunds) {
    }

    public record ProductLine(String name, int quantity, BigDecimal value) {
    }

    /** Skuteczność kodu: ile razy użyty, ile kosztował rabat i ile przyniosły zamówienia z nim. */
    public record CodeLine(String code, int uses, BigDecimal discount, BigDecimal revenue) {
    }

    /** {@code online}: przez operatora płatności; inaczej opłacone albo zwrócone ręcznie. */
    public record MethodLine(boolean online, int payments, BigDecimal paid, int refunds, BigDecimal refunded) {
    }

    private static Totals totals(List<Sale> sales, List<RefundEntry> refunds) {
        BigDecimal shop = sum(sales, SaleChannel.SHOP);
        BigDecimal print = sum(sales, SaleChannel.PRINT);
        BigDecimal gross = shop.add(print);
        BigDecimal refunded = refunds.stream().map(RefundEntry::amount).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal discounts = sales.stream().map(Sale::discount).filter(d -> d != null)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal average = sales.isEmpty() ? BigDecimal.ZERO
                : gross.divide(BigDecimal.valueOf(sales.size()), 2, RoundingMode.HALF_UP);
        return new Totals(gross, shop, print, refunded, gross.subtract(refunded), count(sales, SaleChannel.SHOP),
                count(sales, SaleChannel.PRINT), refunds.size(), average, discounts);
    }

    /** Każdy dzień okresu, także bez sprzedaży, żeby wykres miał ciągłą oś czasu. */
    private static List<Day> days(SalesPeriod period, List<Sale> sales, List<RefundEntry> refunds) {
        Map<LocalDate, BigDecimal[]> byDay = new LinkedHashMap<>();
        for (LocalDate day = period.from(); !day.isAfter(period.to()); day = day.plusDays(1)) {
            byDay.put(day, new BigDecimal[]{BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO});
        }
        sales.forEach(sale -> addTo(byDay, SalesPeriod.dayOf(sale.at()), sale.channel() == SaleChannel.SHOP ? 0 : 1,
                sale.amount()));
        refunds.forEach(refund -> addTo(byDay, SalesPeriod.dayOf(refund.at()), 2, refund.amount()));
        return byDay.entrySet().stream()
                .map(e -> new Day(e.getKey(), e.getValue()[0], e.getValue()[1], e.getValue()[2]))
                .toList();
    }

    private static void addTo(Map<LocalDate, BigDecimal[]> byDay, LocalDate day, int column, BigDecimal amount) {
        BigDecimal[] row = byDay.get(day);
        if (row != null) {
            row[column] = row[column].add(amount);
        }
    }

    private static List<ProductLine> topProducts(List<Sale> sales) {
        Map<String, ProductLine> lines = new LinkedHashMap<>();
        sales.stream().flatMap(sale -> sale.items().stream()).forEach(item -> lines.merge(item.name(),
                new ProductLine(item.name(), item.quantity(), item.value()),
                (a, b) -> new ProductLine(a.name(), a.quantity() + b.quantity(), a.value().add(b.value()))));
        return lines.values().stream()
                .sorted(Comparator.comparing(ProductLine::value).reversed().thenComparing(ProductLine::name))
                .limit(TOP_PRODUCTS)
                .toList();
    }

    private static List<CodeLine> discountCodes(List<Sale> sales) {
        Map<String, List<Sale>> byCode = sales.stream().filter(sale -> sale.discountCode() != null)
                .collect(Collectors.groupingBy(Sale::discountCode, LinkedHashMap::new, Collectors.toList()));
        return byCode.entrySet().stream()
                .map(e -> new CodeLine(e.getKey(), e.getValue().size(),
                        total(e.getValue(), sale -> sale.discount() == null ? BigDecimal.ZERO : sale.discount()),
                        total(e.getValue(), Sale::amount)))
                .sorted(Comparator.comparingInt(CodeLine::uses).reversed().thenComparing(CodeLine::code))
                .toList();
    }

    private static List<MethodLine> methods(List<Sale> sales, List<RefundEntry> refunds) {
        List<MethodLine> lines = new ArrayList<>();
        for (boolean online : new boolean[]{true, false}) {
            List<Sale> paid = sales.stream().filter(sale -> sale.online() == online).toList();
            List<RefundEntry> returned = refunds.stream().filter(refund -> refund.online() == online).toList();
            if (!paid.isEmpty() || !returned.isEmpty()) {
                lines.add(new MethodLine(online, paid.size(), total(paid, Sale::amount), returned.size(),
                        returned.stream().map(RefundEntry::amount).reduce(BigDecimal.ZERO, BigDecimal::add)));
            }
        }
        return lines;
    }

    private static BigDecimal sum(List<Sale> sales, SaleChannel channel) {
        return total(sales.stream().filter(sale -> sale.channel() == channel).toList(), Sale::amount);
    }

    private static int count(List<Sale> sales, SaleChannel channel) {
        return (int) sales.stream().filter(sale -> sale.channel() == channel).count();
    }

    private static BigDecimal total(List<Sale> sales, Function<Sale, BigDecimal> value) {
        return sales.stream().map(value).reduce(BigDecimal.ZERO, BigDecimal::add);
    }
}
