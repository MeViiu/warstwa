package pl.warstwa.api.domain.inventory;

/**
 * To, co klient widzi o produkcie w sklepie WWW poza nazwą i ceną.
 *
 * @param leadTimeDays ile dni roboczych trwa wykonanie, gdy produktu nie ma na półce
 */
public record ShopListing(ProductCategory category, String description, String descriptionEn,
                          FilamentMaterial material, String color, boolean featured, int leadTimeDays) {

    public static ShopListing defaults() {
        return new ShopListing(ProductCategory.OTHER, null, null, null, null, false, Product.DEFAULT_LEAD_TIME_DAYS);
    }
}
