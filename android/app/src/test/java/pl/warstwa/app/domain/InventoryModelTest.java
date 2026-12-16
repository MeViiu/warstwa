package pl.warstwa.app.domain;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.math.BigDecimal;
import java.time.ZoneOffset;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

public class InventoryModelTest {

    private final MaterialItem filament = new MaterialItem(1, MaterialItem.KIND_FILAMENT, "PETG niebieski",
            new BigDecimal("3740"), new BigDecimal("300"), "g", false, "Regał B", "PETG", "#0A2CA5", null);
    private final MaterialItem accessory = new MaterialItem(2, MaterialItem.KIND_ACCESSORY, "Kółko 25 mm",
            new BigDecimal("37"), new BigDecimal("50"), "szt.", true, null, null, null, "Akcesoria");
    private final ProductItem product = new ProductItem(3, "BRL-LOGO", "Brelok z logo", "Logo Keyring",
            new BigDecimal("15"), new BigDecimal("12"), new BigDecimal("10"), false, "IN_STOCK", "S1",
            ProductListing.defaults(), ProductPersonalization.NONE, Arrays.asList(7L, 8L));

    @Test
    public void eachItemTypeDescribesItself() {
        List<InventoryItem> items = Arrays.asList(filament, accessory, product);

        assertEquals("PETG · Regał B", items.get(0).subtitle());
        assertEquals("Akcesoria", items.get(1).subtitle());
        assertEquals("BRL-LOGO · 15,00 zł · dostępny · 2 zdj.", items.get(2).subtitle());
        assertEquals("BRL-IMIE · 12,00 zł · dostępny · z napisem · bez zdjęć", new ProductItem(9, "BRL-IMIE", "Brelok",
                null, new BigDecimal("12"), BigDecimal.TEN, BigDecimal.ONE, false, "IN_STOCK", null, ProductListing.defaults(),
                new ProductPersonalization("Imię", null, 12, true, BigDecimal.ZERO), Collections.emptyList()).subtitle());
        assertEquals(Warehouse.PRODUCTION, items.get(0).warehouse());
        assertEquals(Warehouse.SALES, items.get(2).warehouse());
    }

    @Test
    public void productKeepsDataForEditForm() {
        assertEquals("BRL-LOGO", product.getSku());
        assertEquals("Logo Keyring", product.getNameEn());
        assertEquals(new BigDecimal("15"), product.getPrice());
        assertEquals(new BigDecimal("10"), product.getMinQuantity());
        assertEquals(new BigDecimal("300"), filament.getMinQuantity());
    }

    @Test
    public void accentColorFollowsSpoolColorOrAvailability() {
        assertEquals(0xFF0A2CA5, filament.accentColor());
        assertEquals(Colors.NEUTRAL, accessory.accentColor());
        assertEquals(ProductItem.COLOR_IN_STOCK, product.accentColor());
        assertEquals(ProductItem.COLOR_MADE_TO_ORDER,
                new ProductItem(4, "X", "X", null, BigDecimal.ONE, BigDecimal.ZERO, BigDecimal.ONE, true, "MADE_TO_ORDER", null,
                        ProductListing.defaults(), ProductPersonalization.NONE, Collections.emptyList()).accentColor());
        assertEquals(ProductItem.COLOR_LOW_STOCK,
                new ProductItem(5, "X", "X", null, BigDecimal.ONE, BigDecimal.ONE, BigDecimal.TEN, true, "LOW_STOCK", null,
                        ProductListing.defaults(), ProductPersonalization.NONE, Collections.emptyList()).accentColor());
    }

    @Test
    public void quantitiesUsePolishFormatting() {
        assertEquals("3 740 g", filament.formattedQuantity());
        assertEquals("9,5", Numbers.formatQuantity(new BigDecimal("9.50")));
        assertEquals("1 234,50", Numbers.formatMoney(new BigDecimal("1234.5")));
        assertEquals("—", Numbers.formatQuantity(null));
    }

    @Test
    public void parsesNumbersTypedByUser() {
        assertEquals(new BigDecimal("1200.5"), Numbers.parseDecimal(" 1 200,5 "));
        assertEquals(new BigDecimal("3"), Numbers.parseDecimal("3"));
        assertNull(Numbers.parseDecimal("trzy"));
        assertNull(Numbers.parseDecimal(" "));
    }

    @Test
    public void colorsFromStockAndFromPrinter() {
        assertEquals(0xFF0A2CA5, Colors.parse("#0A2CA5"));
        assertEquals(0xFF0A2CA5, Colors.parse("0A2CA5FF"));
        assertEquals(Colors.NEUTRAL, Colors.parse("XYZ"));
        assertEquals(Colors.NEUTRAL, Colors.parse("GGGGGG"));
        assertEquals(Colors.NEUTRAL, Colors.parse(null));
        assertTrue(Colors.isDark(0xFF000000));
        assertFalse(Colors.isDark(0xFFF2F2F2));
    }

    @Test
    public void trashEntryFormatsDeletionDate() {
        TrashEntry entry = new TrashEntry(1, "Magnes", "2026-11-03T09:05:00Z", Warehouse.PRODUCTION);

        assertEquals("03.11.2026 09:05", entry.displayDate(ZoneOffset.UTC));
        assertEquals("—", new TrashEntry(1, "Magnes", null, Warehouse.PRODUCTION).displayDate(ZoneOffset.UTC));
        assertEquals("—", new TrashEntry(1, "Magnes", "wczoraj", Warehouse.PRODUCTION).displayDate(ZoneOffset.UTC));
    }
}
