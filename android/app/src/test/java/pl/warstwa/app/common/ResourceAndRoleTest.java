package pl.warstwa.app.common;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import pl.warstwa.app.data.remote.dto.Problem;
import pl.warstwa.app.data.session.StaffRole;

import java.util.LinkedHashMap;
import java.util.Map;

public class ResourceAndRoleTest {

    @Test
    public void resourceStatesAreDistinct() {
        Resource<String> loading = Resource.loading();
        Resource<String> success = Resource.success("ok");
        Resource<String> error = Resource.error("Brak sieci");

        assertTrue(loading.isLoading());
        assertFalse(loading.isError());
        assertEquals("ok", success.data());
        assertFalse(success.isLoading());
        assertFalse(success.isError());
        assertTrue(error.isError());
        assertEquals("Brak sieci", error.message());
        assertNull(error.data());
    }

    @Test
    public void eventIsDeliveredOnlyOnce() {
        Event<String> event = new Event<>("Zapisano");

        assertEquals("Zapisano", event.getContentIfNotHandled());
        assertNull(event.getContentIfNotHandled());
    }

    @Test
    public void problemListsFieldErrors() {
        Map<String, String> errors = new LinkedHashMap<>();
        errors.put("name", "nie może być puste");
        errors.put("quantity", "musi być >= 0");

        assertEquals("Popraw zaznaczone pola\nname: nie może być puste\nquantity: musi być >= 0",
                new Problem("Popraw zaznaczone pola", errors).describe());
        assertEquals("Za mało filamentu", new Problem("Za mało filamentu", null).describe());
    }

    @Test
    public void rolesMatchServerPermissions() {
        assertTrue(StaffRole.OWNER.canDeletePermanently());
        assertFalse(StaffRole.MANAGER.canDeletePermanently());
        assertTrue(StaffRole.MANAGER.canUseTrash());
        assertFalse(StaffRole.WAREHOUSE.canUseTrash());
        assertTrue(StaffRole.WAREHOUSE.canEditInventory());
        assertFalse(StaffRole.OPERATOR.canEditInventory());
        assertTrue(StaffRole.OPERATOR.canProduce());
        assertFalse(StaffRole.SALES.canSeeProductionWarehouse());
        assertEquals("Magazynier", StaffRole.WAREHOUSE.displayName());
    }

    @Test
    public void unknownRoleGetsLeastPrivileges() {
        assertEquals(StaffRole.SALES, StaffRole.fromName("ADMIN"));
        assertEquals(StaffRole.SALES, StaffRole.fromName(null));
        assertEquals(StaffRole.MANAGER, StaffRole.fromName("MANAGER"));
    }
}
