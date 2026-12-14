package pl.warstwa.api.application.inventory;

import pl.warstwa.api.domain.inventory.Personalization;
import pl.warstwa.api.domain.inventory.ShopListing;

import java.math.BigDecimal;

/** Dane produktu. {@code quantity} jest używane tylko przy tworzeniu; później stan zmienia przyjęcie lub produkcja. */
public record ProductCommand(String sku, String name, String nameEn, BigDecimal price, BigDecimal quantity,
                             BigDecimal minQuantity, String location, ShopListing listing,
                             Personalization personalization) {

    /** Produkt bez personalizacji. */
    public ProductCommand(String sku, String name, String nameEn, BigDecimal price, BigDecimal quantity,
                          BigDecimal minQuantity, String location, ShopListing listing) {
        this(sku, name, nameEn, price, quantity, minQuantity, location, listing, Personalization.NONE);
    }
}
