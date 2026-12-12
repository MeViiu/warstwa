package pl.warstwa.api.domain.employee;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import pl.warstwa.api.domain.common.InvalidOperationException;

import java.time.Clock;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class EmployeeTest {

    private Employee employee() {
        return new Employee("anna.k", "hash", " Anna Kowalska ", Role.WAREHOUSE);
    }

    @Test
    void activeEmployeeCanLogIn() {
        Employee employee = employee();

        assertThat(employee.canLogIn()).isTrue();
        assertThat(employee.getFullName()).isEqualTo("Anna Kowalska");
    }

    @Test
    void inactiveEmployeeCannotLogIn() {
        Employee employee = employee();

        employee.updateProfile("Anna Kowalska", Role.WAREHOUSE, false);

        assertThat(employee.canLogIn()).isFalse();
    }

    @Test
    void employeeInTrashCannotLogIn() {
        Employee employee = employee();

        employee.softDelete(Clock.systemUTC());

        assertThat(employee.canLogIn()).isFalse();
    }

    @ParameterizedTest
    @ValueSource(strings = {"ab", "Anna", "anna kowalska", "anna@sklep"})
    void usernameMustBeSimpleLowercase(String username) {
        assertThatThrownBy(() -> new Employee(username, "hash", "Anna", Role.SALES))
                .isInstanceOf(InvalidOperationException.class);
    }

    @Test
    void profileRequiresNameAndRole() {
        Employee employee = employee();

        assertThatThrownBy(() -> employee.updateProfile(" ", Role.SALES, true)).isInstanceOf(InvalidOperationException.class);
        assertThatThrownBy(() -> employee.updateProfile("Anna", null, true)).isInstanceOf(InvalidOperationException.class);
    }

    @Test
    void passwordHashCanBeReplaced() {
        Employee employee = employee();

        employee.changePasswordHash("new-hash");

        assertThat(employee.getPasswordHash()).isEqualTo("new-hash");
    }

    @Test
    void onlyManagementSeesPurchasePrices() {
        assertThat(Role.OWNER.seesPurchasePrices()).isTrue();
        assertThat(Role.MANAGER.seesPurchasePrices()).isTrue();
        assertThat(Role.OPERATOR.seesPurchasePrices()).isFalse();
        assertThat(Role.WAREHOUSE.seesPurchasePrices()).isFalse();
        assertThat(Role.SALES.seesPurchasePrices()).isFalse();
    }
}
