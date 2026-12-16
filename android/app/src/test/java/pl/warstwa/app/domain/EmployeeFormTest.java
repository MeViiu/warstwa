package pl.warstwa.app.domain;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.Optional;

import pl.warstwa.app.data.remote.dto.EmployeeDto;
import pl.warstwa.app.data.remote.dto.EmployeeRequest;
import pl.warstwa.app.data.session.StaffRole;

public class EmployeeFormTest {

    private static final String PASSWORD = "bezpieczne-haslo";

    @Test
    public void newAccountNeedsValidLoginAndPassword() {
        assertTrue(new EmployeeForm(true, "Anna K", "Anna", StaffRole.SALES, true, PASSWORD).validate().isPresent());
        assertTrue(new EmployeeForm(true, "an", "Anna", StaffRole.SALES, true, PASSWORD).validate().isPresent());
        assertEquals(Optional.of("Hasło musi mieć co najmniej 12 znaków"),
                new EmployeeForm(true, "anna.k", "Anna", StaffRole.SALES, true, "krotkie").validate());
        assertEquals(Optional.of("Hasło musi mieć co najmniej 12 znaków"),
                new EmployeeForm(true, "anna.k", "Anna", StaffRole.SALES, true, "").validate());
        assertFalse(new EmployeeForm(true, " anna.k ", "Anna", StaffRole.SALES, true, PASSWORD).validate().isPresent());
    }

    @Test
    public void editingKeepsPasswordWhenEmpty() {
        EmployeeForm form = new EmployeeForm(false, "anna.k", " Anna Nowak ", StaffRole.MANAGER, false, "");

        assertFalse(form.validate().isPresent());
        EmployeeRequest request = form.toRequest();
        assertNull(request.password());
        assertEquals("Anna Nowak", request.fullName());
        assertEquals("MANAGER", request.role());
        assertFalse(request.active());
    }

    @Test
    public void editingWithShortNewPasswordIsRejected() {
        assertTrue(new EmployeeForm(false, "anna.k", "Anna", StaffRole.SALES, true, "krotkie").validate().isPresent());
    }

    @Test
    public void nameAndRoleAreRequired() {
        assertEquals(Optional.of("Podaj imię i nazwisko"),
                new EmployeeForm(false, "anna.k", " ", StaffRole.SALES, true, "").validate());
        assertEquals(Optional.of("Wybierz rolę"),
                new EmployeeForm(false, "anna.k", "Anna", null, true, "").validate());
    }

    @Test
    public void onlyManagementSeesEmployeesAndOnlyOwnerChangesThem() {
        assertTrue(StaffRole.OWNER.canManageEmployees());
        assertTrue(StaffRole.MANAGER.canSeeEmployees());
        assertFalse(StaffRole.MANAGER.canManageEmployees());
        assertFalse(StaffRole.WAREHOUSE.canSeeEmployees());
        assertEquals(StaffRole.OPERATOR, new EmployeeDto(1, "op", "Operator", "OPERATOR", true).staffRole());
    }
}
