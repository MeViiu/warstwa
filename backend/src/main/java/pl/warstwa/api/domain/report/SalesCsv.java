package pl.warstwa.api.domain.report;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * Eksport wpłat i zwrotów do CSV dla Excela w polskiej wersji: średnik jako separator, przecinek w kwotach,
 * znacznik BOM dla UTF-8. Tekst wpisany przez klientów nie może zostać wykonany jako formuła arkusza.
 */
public final class SalesCsv {

    static final String HEADER = "Data;Rodzaj;Numer;Klient;Kwota;Rabat;Kod rabatowy;Płatność;Uwagi";
    private static final String BOM = "﻿";
    private static final String LINE_END = "\r\n";
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")
            .withZone(SalesPeriod.ZONE);

    private SalesCsv() {
    }

    public static String write(List<Sale> sales, List<RefundEntry> refunds) {
        List<Row> rows = new ArrayList<>();
        sales.forEach(sale -> rows.add(new Row(sale.at().toEpochMilli(), String.join(";",
                TIME.format(sale.at()), sale.channel() == SaleChannel.SHOP ? "Zamówienie" : "Druk z pliku",
                text(sale.number()), text(sale.customer()), money(sale.amount()), money(sale.discount()),
                text(sale.discountCode()), sale.online() ? "online" : "ręcznie", ""))));
        refunds.forEach(refund -> rows.add(new Row(refund.at().toEpochMilli(), String.join(";",
                TIME.format(refund.at()), "Zwrot", text(refund.number()), "", money(refund.amount().negate()), "", "",
                refund.online() ? "online" : "ręcznie", text(refund.reason())))));
        StringBuilder csv = new StringBuilder(BOM).append(HEADER).append(LINE_END);
        rows.stream().sorted(Comparator.comparingLong(Row::time))
                .forEach(row -> csv.append(row.line()).append(LINE_END));
        return csv.toString();
    }

    /**
     * Znaki nowej linii zamieniane na spacje; pole zaczynające się od =, +, -, @ albo tabulatora dostaje apostrof,
     * żeby arkusz nie potraktował go jak formuły (CSV injection).
     */
    static String text(String value) {
        if (value == null) {
            return "";
        }
        String cell = value.replaceAll("[\\r\\n]+", " ");
        if (!cell.isEmpty() && "=+-@\t".indexOf(cell.charAt(0)) >= 0) {
            cell = "'" + cell;
        }
        if (cell.contains(";") || cell.contains("\"")) {
            cell = "\"" + cell.replace("\"", "\"\"") + "\"";
        }
        return cell;
    }

    static String money(BigDecimal amount) {
        return amount == null ? "" : amount.setScale(2, RoundingMode.HALF_UP).toPlainString().replace('.', ',');
    }

    private record Row(long time, String line) {
    }
}
