package pl.warstwa.api.application.employee;

import pl.warstwa.api.domain.employee.Role;

/** Przy edycji puste {@code password} oznacza: nie zmieniaj hasła. Login można ustawić tylko przy tworzeniu. */
public record EmployeeCommand(String username, String fullName, Role role, boolean active, String password) {
}
