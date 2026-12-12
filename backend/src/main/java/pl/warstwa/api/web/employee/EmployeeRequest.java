package pl.warstwa.api.web.employee;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import pl.warstwa.api.application.employee.EmployeeCommand;
import pl.warstwa.api.domain.employee.Role;

/** {@code password} jest wymagane przy tworzeniu; przy edycji puste oznacza brak zmiany. */
public record EmployeeRequest(
        @NotBlank @Size(max = 40) String username,
        @NotBlank @Size(max = 120) String fullName,
        @NotNull Role role,
        boolean active,
        @Size(max = 128) String password) {

    public EmployeeCommand toCommand() {
        return new EmployeeCommand(username, fullName, role, active, password);
    }
}
