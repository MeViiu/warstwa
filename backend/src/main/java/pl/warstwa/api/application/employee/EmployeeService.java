package pl.warstwa.api.application.employee;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pl.warstwa.api.application.common.SoftDeleteCrudService;
import pl.warstwa.api.domain.common.InvalidOperationException;
import pl.warstwa.api.domain.employee.Employee;
import pl.warstwa.api.domain.employee.Role;
import pl.warstwa.api.infrastructure.persistence.EmployeeRepository;

import java.time.Clock;

@Service
public class EmployeeService extends SoftDeleteCrudService<Employee> {

    static final int MIN_PASSWORD_LENGTH = 12;

    private final EmployeeRepository repository;
    private final PasswordEncoder passwordEncoder;

    public EmployeeService(EmployeeRepository repository, PasswordEncoder passwordEncoder, Clock clock) {
        super(repository, clock, "Pracownik");
        this.repository = repository;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional
    public Employee create(EmployeeCommand command) {
        if (repository.existsByUsername(command.username())) {
            throw new InvalidOperationException("Login " + command.username() + " jest już zajęty");
        }
        Employee employee = new Employee(command.username(), encode(command.password()), command.fullName(), command.role());
        employee.updateProfile(command.fullName(), command.role(), command.active());
        return repository.save(employee);
    }

    @Transactional
    public Employee update(Long id, EmployeeCommand command) {
        Employee employee = getActive(id);
        boolean staysActiveOwner = command.role() == Role.OWNER && command.active();
        if (!staysActiveOwner) {
            ensureNotLastActiveOwner(employee);
        }
        employee.updateProfile(command.fullName(), command.role(), command.active());
        if (command.password() != null && !command.password().isBlank()) {
            employee.changePasswordHash(encode(command.password()));
        }
        return employee;
    }

    @Override
    protected void ensureCanBeTrashed(Employee employee) {
        ensureNotLastActiveOwner(employee);
    }

    /** System zawsze musi mieć kogoś, kto może zarządzać kontami i trwale usuwać dane. */
    private void ensureNotLastActiveOwner(Employee employee) {
        boolean isActiveOwner = employee.getRole() == Role.OWNER && employee.isActive();
        if (isActiveOwner && repository.countByRoleAndActiveTrueAndDeletedAtIsNull(Role.OWNER) <= 1) {
            throw new InvalidOperationException("Musi zostać co najmniej jeden aktywny właściciel");
        }
    }

    private String encode(String password) {
        if (password == null || password.length() < MIN_PASSWORD_LENGTH) {
            throw new InvalidOperationException("Hasło musi mieć co najmniej " + MIN_PASSWORD_LENGTH + " znaków");
        }
        return passwordEncoder.encode(password);
    }
}
