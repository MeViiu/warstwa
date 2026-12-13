package pl.warstwa.api.domain.inventory;

import org.junit.jupiter.api.Test;
import pl.warstwa.api.domain.common.InvalidOperationException;
import pl.warstwa.api.domain.common.StockUnit;
import pl.warstwa.api.domain.common.Warehouse;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ProductListingTest {

    private Product product(String quantity, String min) {
        return new Product(" brl-logo ", "Brelok", new BigDecimal("19.90"), new BigDecimal(quantity),
                new BigDecimal(min), "A1");
    }

    @Test
    void newProductHasDefaultShopListing() {
        Product product = product("5", "2");

        assertThat(product.shopListing()).isEqualTo(ShopListing.defaults());
        assertThat(product.getCategory()).isEqualTo(ProductCategory.OTHER);
        assertThat(product.isFeatured()).isFalse();
        assertThat(product.getLeadTimeDays()).isEqualTo(Product.DEFAULT_LEAD_TIME_DAYS);
    }

    @Test
    void listingFieldsAreStoredAndBlanksBecomeNull() {
        Product product = product("5", "2");

        product.changeShopListing(new ShopListing(ProductCategory.KEYRINGS, " Opis ", "  ",
                FilamentMaterial.PLA, " czarny ", true, 7));

        ShopListing listing = product.shopListing();
        assertThat(listing.category()).isEqualTo(ProductCategory.KEYRINGS);
        assertThat(listing.description()).isEqualTo("Opis");
        assertThat(listing.descriptionEn()).isNull();
        assertThat(listing.material()).isEqualTo(FilamentMaterial.PLA);
        assertThat(listing.color()).isEqualTo("czarny");
        assertThat(listing.featured()).isTrue();
        assertThat(listing.leadTimeDays()).isEqualTo(7);
    }

    @Test
    void missingListingOrCategoryFallsBackToDefaults() {
        Product product = product("5", "2");
        product.changeShopListing(new ShopListing(ProductCategory.LAMPS, "x", null, null, null, true, 5));

        product.changeShopListing(null);
        assertThat(product.shopListing()).isEqualTo(ShopListing.defaults());

        product.changeShopListing(new ShopListing(null, null, null, null, null, false, 5));
        assertThat(product.getCategory()).isEqualTo(ProductCategory.OTHER);
    }

    @Test
    void leadTimeMustBeBetweenOneAndSixtyDays() {
        Product product = product("5", "2");

        assertThatThrownBy(() -> product.changeShopListing(new ShopListing(null, null, null, null, null, false, 0)))
                .isInstanceOf(InvalidOperationException.class);
        assertThatThrownBy(() -> product.changeShopListing(new ShopListing(null, null, null, null, null, false, 61)))
                .isInstanceOf(InvalidOperationException.class)
                .hasMessage("Czas wykonania musi wynosić od 1 do 60 dni");
        product.changeShopListing(new ShopListing(null, null, null, null, null, false, 1));
        product.changeShopListing(new ShopListing(null, null, null, null, null, false, 60));
        assertThat(product.getLeadTimeDays()).isEqualTo(60);
    }

    @Test
    void skuIsNormalizedAndRequired() {
        Product product = product("5", "2");

        assertThat(product.getSku()).isEqualTo("BRL-LOGO");
        assertThatThrownBy(() -> product.changeSku(" ")).hasMessage("SKU jest wymagane");
        assertThatThrownBy(() -> product.changeSku(null)).isInstanceOf(InvalidOperationException.class);
    }

    @Test
    void priceMustBePositive() {
        Product product = product("5", "2");

        assertThatThrownBy(() -> product.changePrice(BigDecimal.ZERO)).hasMessage("Cena musi być większa od zera");
        assertThatThrownBy(() -> product.changePrice(null)).isInstanceOf(InvalidOperationException.class);
        product.changePrice(new BigDecimal("0.01"));
        assertThat(product.getPrice()).isEqualByComparingTo("0.01");
    }

    @Test
    void englishNameIsTrimmedAndBlankMeansNone() {
        Product product = product("5", "2");

        product.changeEnglishName(" Logo Keyring ");
        assertThat(product.getNameEn()).isEqualTo("Logo Keyring");
        product.changeEnglishName(" ");
        assertThat(product.getNameEn()).isNull();
        product.changeEnglishName(null);
        assertThat(product.getNameEn()).isNull();
    }

    @Test
    void availabilityFollowsStock() {
        assertThat(product("0", "2").availability()).isEqualTo(Availability.MADE_TO_ORDER);
        assertThat(product("1", "2").availability()).isEqualTo(Availability.LOW_STOCK);
        assertThat(product("2", "2").availability()).isEqualTo(Availability.IN_STOCK);
    }

    @Test
    void productIsCountedInPiecesInSalesWarehouse() {
        Product product = product("5", "2");

        assertThat(product.unit()).isEqualTo(StockUnit.PIECE);
        assertThat(product.warehouse()).isEqualTo(Warehouse.SALES);
    }
}
