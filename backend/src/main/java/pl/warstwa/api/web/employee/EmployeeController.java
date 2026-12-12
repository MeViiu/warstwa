package pl.warstwa.api.web.employee;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import pl.warstwa.api.application.common.SoftDeleteCrudService;
import pl.warstwa.api.application.employee.EmployeeService;
import pl.warstwa.api.domain.employee.Employee;
import pl.warstwa.api.domain.employee.Role;
import pl.warstwa.api.infrastructure.security.Roles;
import pl.warstwa.api.web.common.TrashableController;

import java.time.Instant;
import java.util.List;

/** Odczyt: właściciel i kierownik. Zmiany (także kosz): tylko właściciel, patrz SecurityConfig. */
@RestController
@RequestMapping("/api/v1/employees")
public class EmployeeController extends TrashableController<Employee, EmployeeController.EmployeeResponse> {

    private final EmployeeService service;

    public EmployeeController(EmployeeService service) {
        this.service = service;
    }

    @GetMapping
    @PreAuthorize(Roles.EMPLOYEES_READ)
    public List<EmployeeResponse> list() {
        return service.findActive().stream().map(this::toResponse).toList();
    }

    @GetMapping("/{id}")
    @PreAuthorize(Roles.EMPLOYEES_READ)
    public EmployeeResponse get(@PathVariable Long id) {
        return toResponse(service.getActive(id));
    }

    @PostMapping
    @PreAuthorize(Roles.OWNER)
    @ResponseStatus(HttpStatus.CREATED)
    public EmployeeResponse create(@Valid @RequestBody EmployeeRequest request) {
        return toResponse(service.create(request.toCommand()));
    }

    @PutMapping("/{id}")
    @PreAuthorize(Roles.OWNER)
    public EmployeeResponse update(@PathVariable Long id, @Valid @RequestBody EmployeeRequest request) {
        return toResponse(service.update(id, request.toCommand()));
    }

    @Override
    protected SoftDeleteCrudService<Employee> service() {
        return service;
    }

    @Override
    protected EmployeeResponse toResponse(Employee employee) {
        return new EmployeeResponse(employee.getId(), employee.getUsername(), employee.getFullName(),
                employee.getRole(), employee.isActive(), employee.getDeletedAt());
    }

    /** Skrót hasła nigdy nie opuszcza serwera. */
    public record EmployeeResponse(Long id, String username, String fullName, Role role, boolean active,
                                   Instant deletedAt) {
    }
}
