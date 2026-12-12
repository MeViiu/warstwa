package pl.warstwa.api.application.inventory;

import java.math.BigDecimal;

/** Dane produktu. {@code quantity} jest używane tylko przy tworzeniu; później stan zmienia przyjęcie lub produkcja. */
public record ProductCommand(String sku, String name, BigDecimal price, BigDecimal quantity,
                             BigDecimal minQuantity, String location) {
}