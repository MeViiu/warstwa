package pl.warstwa.shop.print;

import java.util.Map;

/**
 * Wycena do podmiany na stronie bez przeładowania. Teksty są już sformatowane w języku strony,
 * więc skrypt w przeglądarce tylko je wstawia (zawsze jako tekst, nie HTML).
 */
public record LiveQuote(String price, String unitPrice, String priceFor, String size, String volume, String grams,
                        String time, String ready, boolean minimumApplied, String material,
                        Map<String, String> totals, Map<String, String> shipping, Map<String, String> alternatives,
                        String cheapest, String parts) {
}
