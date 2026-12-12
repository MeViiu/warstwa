package pl.warstwa.api.domain.inventory;

import java.math.BigDecimal;

/** Pozycja, którą można sprzedać w sklepie. */
public interface Sellable {

    String getSku();

    BigDecimal getPrice();

    Availability availability();
}
