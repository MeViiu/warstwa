package pl.warstwa.app.data.remote.dto;

import java.math.BigDecimal;
import java.util.Collections;
import java.util.List;

public record SalesReportDto(
        String from,
        String to,
        Totals totals,
        List<Day> days,
        List<TopProduct> topProducts,
        List<DiscountCodeStat> discountCodes,
        List<PaymentMethodStat> methods
) {
    public record Totals(
            BigDecimal net,
            BigDecimal gross,
            BigDecimal refunds,
            int refundCount,
            BigDecimal shop,
            int shopCount,
            BigDecimal print,
            int printCount,
            BigDecimal average,
            BigDecimal discounts
    ) {
    }

    public record Day(String date, BigDecimal shop, BigDecimal print, BigDecimal refunds) {
    }

    public record TopProduct(String name, int quantity, BigDecimal value) {
    }

    public record DiscountCodeStat(String code, int uses, BigDecimal discount, BigDecimal revenue) {
    }

    public record PaymentMethodStat(boolean online, int payments, int refunds, BigDecimal paid) {
    }

    public List<Day> safeDays() {
        return days == null ? Collections.emptyList() : days;
    }

    public List<TopProduct> safeTopProducts() {
        return topProducts == null ? Collections.emptyList() : topProducts;
    }

    public List<DiscountCodeStat> safeDiscountCodes() {
        return discountCodes == null ? Collections.emptyList() : discountCodes;
    }

    public List<PaymentMethodStat> safeMethods() {
        return methods == null ? Collections.emptyList() : methods;
    }
}