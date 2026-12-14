package pl.warstwa.shop.catalog;

import java.io.Serializable;
import java.math.BigDecimal;

/** Rabat policzony przez serwer dla aktualnej zawartości koszyka. */
public record Discount(String code, BigDecimal amount) implements Serializable {
}
