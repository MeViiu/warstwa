package pl.warstwa.api.domain.inventory;

import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import pl.warstwa.api.domain.common.InsufficientStockException;
import pl.warstwa.api.domain.common.InvalidOperationException;
import pl.warstwa.api.domain.common.StockUnit;
import pl.warstwa.api.domain.common.Warehouse;

import java.math.BigDecimal;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class InventoryItemTest {

    private static BigDecimal dec(String value) {
        return new BigDecimal(value);
    }

    private static Filament plaBlack(String grams) {
        return new Filament("PLA czarny", FilamentMaterial.PLA, "#000000", dec(grams), dec("300"), "B1");
    }

    private static Accessory rings(String pieces) {
        return new Accessory("Kółko 25 mm", "Akcesoria", dec(pieces), dec("50"), "C3");
    }

    @Nested
    class Polymorphism {

        @Test
        void eachItemTypeDefinesItsOwnUnitAndWarehouse() {
            List<InventoryItem> items = List.of(
                    plaBlack("1000"),
                    rings("10"),
                    new Product("BRL", "Brelok", dec("15"), dec("3"), dec("1"), null));

            assertThat(items).extracting(InventoryItem::unit)
                    .containsExactly(StockUnit.GRAM, StockUnit.PIECE, StockUnit.PIECE);
            assertThat(items).extracting(InventoryItem::warehouse)
                    .containsExactly(Warehouse.PRODUCTION, Warehouse.PRODUCTION, Warehouse.SALES);
        }

        @Test
        void materialKindsAreDistinguished() {
            assertThat(plaBlack("1").kind()).isEqualTo(MaterialKind.FILAMENT);
            assertThat(rings("1").kind()).isEqualTo(MaterialKind.ACCESSORY);
        }
    }

    @Nested
    class LowStock {

        @Test
        void isLowBelowThreshold() {
            assertThat(plaBlack("299.99").isLow()).isTrue();
        }

        @Test
        void isNotLowExactlyAtThreshold() {
            assertThat(plaBlack("300").isLow()).isFalse();
        }
    }

    @Nested
    class Consume {

        @Test
        void subtractsAmount() {
            Filament filament = plaBlack("100");

            filament.consume(dec("9.5"));

            assertThat(filament.getQuantity()).isEqualByComparingTo("90.5");
        }

        @Test
        void allowsConsumingEverything() {
            Filament filament = plaBlack("9");

            filament.consume(dec("9"));

            assertThat(filament.getQuantity()).isEqualByComparingTo("0");
        }

        @Test
        void rejectsMoreThanAvailable() {
            Filament filament = plaBlack("8");

            assertThatThrownBy(() -> filament.consume(dec("9")))
                    .isInstanceOf(InsufficientStockException.class)
                    .hasMessage("Za mało: PLA czarny (potrzeba 9 g, dostępne 8 g)");
            assertThat(filament.getQuantity()).isEqualByComparingTo("8");
        }

        @ParameterizedTest
        @ValueSource(strings = {"0", "-1"})
        void rejectsNonPositiveAmount(String amount) {
            assertThatThrownBy(() -> plaBlack("10").consume(dec(amount)))
                    .isInstanceOf(InvalidOperationException.class)
                    .hasMessage("Ilość musi być większa od zera");
        }

        @Test
        void rejectsNullAmount() {
            assertThatThrownBy(() -> plaBlack("10").consume(null)).isInstanceOf(InvalidOperationException.class);
        }

        @Test
        void rejectsFractionOfPiece() {
            assertThatThrownBy(() -> rings("10").consume(dec("1.5")))
                    .isInstanceOf(InvalidOperationException.class)
                    .hasMessageContaining("szt.");
        }

        @Test
        void acceptsWholePieceWrittenWithDecimals() {
            Accessory accessory = rings("10");

            accessory.consume(dec("2.00"));

            assertThat(accessory.getQuantity()).isEqualByComparingTo("8");
        }
    }

    @Nested
    class RestockAndCount {

        @Test
        void restockAddsAmount() {
            Accessory accessory = rings("10");

            accessory.restock(dec("5"));

            assertThat(accessory.getQuantity()).isEqualByComparingTo("15");
        }

        @Test
        void restockRejectsZero() {
            assertThatThrownBy(() -> rings("10").restock(BigDecimal.ZERO)).isInstanceOf(InvalidOperationException.class);
        }

        @Test
        void countSetsExactQuantityIncludingZero() {
            Accessory accessory = rings("10");

            accessory.correctQuantity(BigDecimal.ZERO);

            assertThat(accessory.getQuantity()).isEqualByComparingTo("0");
        }

        @Test
        void countRejectsNegative() {
            assertThatThrownBy(() -> rings("10").correctQuantity(dec("-1")))
                    .isInstanceOf(InvalidOperationException.class)
                    .hasMessage("Stan nie może być ujemny");
        }
    }

    @Nested
    class Details {

        @Test
        void trimsName() {
            Accessory accessory = rings("1");

            accessory.updateDetails("  Magnes  ", dec("5"), "C1");

            assertThat(accessory.getName()).isEqualTo("Magnes");
            assertThat(accessory.getMinQuantity()).isEqualByComparingTo("5");
            assertThat(accessory.getLocation()).isEqualTo("C1");
        }

        @Test
        void rejectsBlankName() {
            assertThatThrownBy(() -> rings("1").updateDetails(" ", dec("5"), null))
                    .isInstanceOf(InvalidOperationException.class);
        }

        @Test
        void rejectsNegativeThreshold() {
            assertThatThrownBy(() -> rings("1").updateDetails("Magnes", dec("-1"), null))
                    .isInstanceOf(InvalidOperationException.class)
                    .hasMessage("Próg minimalny nie może być ujemny");
        }
    }

    @Nested
    class FilamentRules {

        @Test
        void normalizesColorAndQrCode() {
            Filament filament = plaBlack("1");

            filament.describe(FilamentMaterial.PETG, " #0a2ca5 ", "  QR-001 ");

            assertThat(filament.getColorHex()).isEqualTo("#0A2CA5");
            assertThat(filament.getQrCode()).isEqualTo("QR-001");
            assertThat(filament.getMaterial()).isEqualTo(FilamentMaterial.PETG);
        }

        @Test
        void blankQrCodeIsStoredAsNull() {
            Filament filament = plaBlack("1");

            filament.describe(FilamentMaterial.PLA, "#000000", " ");

            assertThat(filament.getQrCode()).isNull();
        }

        @ParameterizedTest
        @ValueSource(strings = {"000000", "#00000", "#GGGGGG", ""})
        void rejectsInvalidColor(String color) {
            assertThatThrownBy(() -> plaBlack("1").describe(FilamentMaterial.PLA, color, null))
                    .isInstanceOf(InvalidOperationException.class);
        }

        @Test
        void requiresMaterial() {
            assertThatThrownBy(() -> plaBlack("1").describe(null, "#000000", null))
                    .isInstanceOf(InvalidOperationException.class);
        }

        @Test
        void purchasePriceCannotBeNegative() {
            Filament filament = plaBlack("1");

            assertThatThrownBy(() -> filament.changePurchasePrice(dec("-0.01"))).isInstanceOf(InvalidOperationException.class);
            filament.changePurchasePrice(dec("0.12"));
            assertThat(filament.getPurchasePricePerUnit()).isEqualByComparingTo("0.12");
        }
    }

    @Nested
    class ProductRules {

        private Product product(String quantity) {
            return new Product(" brl-logo ", "Brelok", dec("15"), dec(quantity), dec("5"), null);
        }

        @Test
        void skuIsNormalized() {
            assertThat(product("1").getSku()).isEqualTo("BRL-LOGO");
        }

        @Test
        void availabilityDependsOnStock() {
            assertThat(product("0").availability()).isEqualTo(Availability.MADE_TO_ORDER);
            assertThat(product("4").availability()).isEqualTo(Availability.LOW_STOCK);
            assertThat(product("5").availability()).isEqualTo(Availability.IN_STOCK);
        }

        @ParameterizedTest
        @ValueSource(strings = {"0", "-5"})
        void priceMustBePositive(String price) {
            assertThatThrownBy(() -> product("1").changePrice(dec(price))).isInstanceOf(InvalidOperationException.class);
        }

        @Test
        void skuIsRequired() {
            assertThatThrownBy(() -> product("1").changeSku(" ")).isInstanceOf(InvalidOperationException.class);
        }
    }
}
