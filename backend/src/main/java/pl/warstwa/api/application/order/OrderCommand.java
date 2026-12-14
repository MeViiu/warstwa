package pl.warstwa.api.application.order;

import pl.warstwa.api.domain.common.CustomerLanguage;

import java.util.List;

/**
 * {@code discountCode} jest opcjonalny; serwer sprawdza go przy składaniu zamówienia.
 * {@code language}: język maili do klienta (null = polski).
 */
public record OrderCommand(String customerName, String customerEmail, List<Line> lines, String discountCode,
                           CustomerLanguage language) {

    public record Line(Long productId, int quantity) {
    }
}
