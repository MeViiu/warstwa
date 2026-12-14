package pl.warstwa.shop.catalog;

import java.util.List;

/**
 * Zamówienie wysyłane do serwera. Bez cen: ceny (także dopłaty za napisy) zawsze liczy serwer.
 *
 * @param language język maili do klienta: PL albo EN, jak wersja sklepu, w której zamawiał
 */
public record OrderRequest(String customerName, String customerEmail, List<Line> lines, String discountCode,
                           String language) {

    /** {@code personalization}: napis klienta na tej pozycji albo null. */
    public record Line(String sku, int quantity, String personalization) {
    }
}
