package pl.warstwa.shop.catalog;

import java.io.Serializable;
import java.math.BigDecimal;

/** Przyjęte zamówienie. Serializowalne, bo trafia do sesji jako dane strony z podziękowaniem. */
public record PlacedOrder(String number, BigDecimal total, String discountCode, BigDecimal discountAmount)
        implements Serializable {
}
