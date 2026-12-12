package pl.warstwa.api.application.employee;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;
import pl.warstwa.api.domain.common.InvalidOperationException;
import pl.warstwa.api.domain.employee.Employee;
import pl.warstwa.api.domain.employee.Role;
import pl.warstwa.api.infrastructure.persistence.EmployeeRepository;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class EmployeeServiceTest {
    private static final Instant NOW = Instant.parse("2026-11-03T12:00:00Z");
    private static final Clock CLOCK = Clock.fixed(NOW, ZoneOffset.UTC);


    @Mock
    private EmployeeRepository repository;
    @Mock
    private PasswordEncoder encoder;

    @Test
    void createEncodesPassword() {
        when(encoder.encode("bardzo-dlugie-haslo")).thenReturn("{bcrypt}hash");
        when(repository.save(any(Employee.class))).thenAnswer(invocation -> invocation.getArgument(0));
        EmployeeService service = new EmployeeService(repository, encoder, CLOCK);

        Employee employee = service.create(new EmployeeCommand("anna", "Anna", Role.SALES, true, "bardzo-dlugie-haslo"));

        assertThat(employee.getPasswordHash()).isEqualTo("{bcrypt}hash");
        assertThat(employee.isActive()).isTrue();
    }

    @Test
    void createCanStartInactive() {
        when(encoder.encode(anyString())).thenReturn("hash");
        when(repository.save(any(Employee.class))).thenAnswer(invocation -> invocation.getArgument(0));
        EmployeeService service = new EmployeeService(repository, encoder, CLOCK);

        Employee employee = service.create(new EmployeeCommand("anna", "Anna", Role.SALES, false, "bardzo-dlugie-haslo"));

        assertThat(employee.isActive()).isFalse();
    }

    @Test
    void rejectsShortPassword() {
        EmployeeService service = new EmployeeService(repository, encoder, CLOCK);

        assertThatThrownBy(() -> service.create(new EmployeeCommand("anna", "Anna", Role.SALES, true, "12345678901")))
                .isInstanceOf(InvalidOperationException.class)
                .hasMessage("Hasło musi mieć co najmniej 12 znaków");
    }

    @Test
    void rejectsTakenUsername() {
        when(repository.existsByUsername("anna")).thenReturn(true);
        EmployeeService service = new EmployeeService(repository, encoder, CLOCK);

        assertThatThrownBy(() -> service.create(new EmployeeCommand("anna", "Anna", Role.SALES, true, "bardzo-dlugie-haslo")))
                .isInstanceOf(InvalidOperationException.class);
    }

    @Test
    void updateWithoutPasswordKeepsOldHash() {
        Employee employee = new Employee("anna", "old-hash", "Anna", Role.SALES);
        when(repository.findByIdAndDeletedAtIsNull(1L)).thenReturn(Optional.of(employee));
        EmployeeService service = new EmployeeService(repository, encoder, CLOCK);

        service.update(1L, new EmployeeCommand("anna", "Anna Nowak", Role.MANAGER, false, " "));

        assertThat(employee.getPasswordHash()).isEqualTo("old-hash");
        assertThat(employee.getRole()).isEqualTo(Role.MANAGER);
        assertThat(employee.isActive()).isFalse();
        verify(encoder, never()).encode(anyString());
    }

    @Test
    void updateWithPasswordReplacesHash() {
        Employee employee = new Employee("anna", "old-hash", "Anna", Role.SALES);
        when(repository.findByIdAndDeletedAtIsNull(1L)).thenReturn(Optional.of(employee));
        when(encoder.encode("nowe-dlugie-haslo")).thenReturn("new-hash");
        EmployeeService service = new EmployeeService(repository, encoder, CLOCK);

        service.update(1L, new EmployeeCommand("anna", "Anna", Role.SALES, true, "nowe-dlugie-haslo"));

        assertThat(employee.getPasswordHash()).isEqualTo("new-hash");
    }

    @Test
    void lastActiveOwnerCannotLoseOwnerRights() {
        Employee owner = new Employee("szef", "hash", "Szef", Role.OWNER);
        when(repository.findByIdAndDeletedAtIsNull(1L)).thenReturn(Optional.of(owner));
        when(repository.countByRoleAndActiveTrueAndDeletedAtIsNull(Role.OWNER)).thenReturn(1L);
        EmployeeService service = new EmployeeService(repository, encoder, CLOCK);

        assertThatThrownBy(() -> service.update(1L, new EmployeeCommand("szef", "Szef", Role.MANAGER, true, null)))
                .isInstanceOf(InvalidOperationException.class)
                .hasMessage("Musi zostać co najmniej jeden aktywny właściciel");
        assertThatThrownBy(() -> service.update(1L, new EmployeeCommand("szef", "Szef", Role.OWNER, false, null)))
                .isInstanceOf(InvalidOperationException.class);
        assertThatThrownBy(() -> service.moveToTrash(1L)).isInstanceOf(InvalidOperationException.class);
        assertThat(owner.getRole()).isEqualTo(Role.OWNER);
        assertThat(owner.isDeleted()).isFalse();
    }

    @Test
    void ownerCanStepDownWhenAnotherOwnerExists() {
        Employee owner = new Employee("szef", "hash", "Szef", Role.OWNER);
        when(repository.findByIdAndDeletedAtIsNull(1L)).thenReturn(Optional.of(owner));
        when(repository.countByRoleAndActiveTrueAndDeletedAtIsNull(Role.OWNER)).thenReturn(2L);
        EmployeeService service = new EmployeeService(repository, encoder, CLOCK);

        service.update(1L, new EmployeeCommand("szef", "Szef", Role.MANAGER, true, null));

        assertThat(owner.getRole()).isEqualTo(Role.MANAGER);
    }

    @Test
    void editingOwnerWhoStaysOwnerSkipsTheCheck() {
        Employee owner = new Employee("szef", "hash", "Szef", Role.OWNER);
        when(repository.findByIdAndDeletedAtIsNull(1L)).thenReturn(Optional.of(owner));
        EmployeeService service = new EmployeeService(repository, encoder, CLOCK);

        service.update(1L, new EmployeeCommand("szef", "Szef Firmy", Role.OWNER, true, null));

        assertThat(owner.getFullName()).isEqualTo("Szef Firmy");
        verify(repository, never()).countByRoleAndActiveTrueAndDeletedAtIsNull(any());
    }
}
