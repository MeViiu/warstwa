package pl.warstwa.api.infrastructure.persistence;

import pl.warstwa.api.domain.employee.Employee;
import pl.warstwa.api.domain.employee.Role;

import java.util.Optional;

public interface EmployeeRepository extends SoftDeletableRepository<Employee> {

    Optional<Employee> findByUsername(String username);

    boolean existsByUsername(String username);

    long countByRoleAndActiveTrueAndDeletedAtIsNull(Role role);
}
