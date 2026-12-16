package pl.warstwa.app.domain;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.math.BigDecimal;
import java.util.Optional;

import pl.warstwa.app.data.remote.dto.MaterialRequest;

public class MaterialFormTest {

    private static MaterialForm filament(String name, String material, String color, String quantity, String min) {
        return new MaterialForm(MaterialItem.KIND_FILAMENT, name, material, color, null, quantity, min, " Regał B ");
    }

    private static MaterialForm accessory(String quantity) {
        return new MaterialForm(MaterialItem.KIND_ACCESSORY, "Kółko 25 mm", null, null, "Akcesoria", quantity, "50", "");
    }

    @Test
    public void validFilamentBuildsRequestWithNormalizedValues() {
        MaterialForm form = filament(" PETG niebieski ", "PETG", "0a2ca5", "1 000,5", "300");

        assertFalse(form.validate().isPresent());
        MaterialRequest request = form.toRequest();
        assertEquals("FILAMENT", request.kind());
        assertEquals("PETG niebieski", request.name());
        assertEquals("#0A2CA5", request.colorHex());
        assertEquals(new BigDecimal("1000.5"), request.quantity());
        assertEquals("Regał B", request.location());
        assertNull(request.category());
    }

    @Test
    public void accessoryRequestHasNoFilamentFields() {
        MaterialRequest request = accessory("37").toRequest();

        assertEquals("ACCESSORY", request.kind());
        assertNull(request.material());
        assertNull(request.colorHex());
        assertEquals("Akcesoria", request.category());
        assertNull(request.location());
    }

    @Test
    public void nameIsRequired() {
        assertEquals(Optional.of("Podaj nazwę"), filament("  ", "PLA", "#000000", "1", "1").validate());
    }

    @Test
    public void quantityMustBeNonNegativeNumber() {
        assertTrue(filament("PLA", "PLA", "#000000", "abc", "1").validate().isPresent());
        assertTrue(filament("PLA", "PLA", "#000000", "-1", "1").validate().isPresent());
        assertTrue(filament("PLA", "PLA", "#000000", "1", "").validate().isPresent());
        assertFalse(filament("PLA", "PLA", "#000000", "0", "0").validate().isPresent());
    }

    @Test
    public void filamentNeedsKnownMaterialAndValidColor() {
        assertEquals(Optional.of("Wybierz materiał filamentu"), filament("X", "NYLON", "#000000", "1", "1").validate());
        assertTrue(filament("X", "PLA", "#00000", "1", "1").validate().isPresent());
        assertTrue(filament("X", "PLA", "zielony", "1", "1").validate().isPresent());
    }

    @Test
    public void accessoriesAreCountedInWholePieces() {
        assertEquals(Optional.of("Akcesoria liczymy w całych sztukach"), accessory("1,5").validate());
        assertFalse(accessory("2,00").validate().isPresent());
    }
}
