package pl.warstwa.api.application.auth;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;
import pl.warstwa.api.domain.employee.Employee;
import pl.warstwa.api.domain.employee.Role;
import pl.warstwa.api.infrastructure.persistence.EmployeeRepository;
import pl.warstwa.api.infrastructure.security.JwtTokenService;
import pl.warstwa.api.infrastructure.security.LoginAttemptLimiter;

import java.time.Clock;
import java.time.Duration;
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
class AuthServiceTest {
    private static final Instant NOW = Instant.parse("2026-11-03T12:00:00Z");
    private static final Clock CLOCK = Clock.fixed(NOW, ZoneOffset.UTC);


    @Mock
    private EmployeeRepository repository;
    @Mock
    private PasswordEncoder encoder;
    @Mock
    private JwtTokenService tokens;

    private final LoginAttemptLimiter limiter = new LoginAttemptLimiter(2, Duration.ofMinutes(15), CLOCK);

    private AuthService service() {
        when(encoder.encode(anyString())).thenReturn("dummy");
        return new AuthService(repository, encoder, tokens, limiter);
    }

    @Test
    void successfulLoginIssuesToken() {
        Employee anna = new Employee("anna", "hash", "Anna", Role.SALES);
        when(repository.findByUsername("anna")).thenReturn(Optional.of(anna));
        when(encoder.matches("haslo", "hash")).thenReturn(true);
        when(tokens.issue(anna)).thenReturn(new JwtTokenService.IssuedToken("jwt", NOW));
        AuthService service = service();

        LoginResult result = service.login("anna", "haslo");

        assertThat(result.token()).isEqualTo("jwt");
        assertThat(result.role()).isEqualTo(Role.SALES);
    }

    @Test
    void unknownUserStillChecksPasswordAgainstDummyHash() {
        when(repository.findByUsername("ktos")).thenReturn(Optional.empty());
        AuthService service = service();

        assertThatThrownBy(() -> service.login("ktos", "haslo")).isInstanceOf(AuthenticationFailedException.class);
        verify(encoder).matches("haslo", "dummy");
    }

    @Test
    void inactiveEmployeeCannotLogInEvenWithCorrectPassword() {
        Employee anna = new Employee("anna", "hash", "Anna", Role.SALES);
        anna.updateProfile("Anna", Role.SALES, false);
        when(repository.findByUsername("anna")).thenReturn(Optional.of(anna));
        when(encoder.matches("haslo", "hash")).thenReturn(true);
        AuthService service = service();

        assertThatThrownBy(() -> service.login("anna", "haslo")).isInstanceOf(AuthenticationFailedException.class);
        verify(tokens, never()).issue(any());
    }

    @Test
    void repeatedFailuresBlockLogin() {
        Employee anna = new Employee("anna", "hash", "Anna", Role.SALES);
        when(repository.findByUsername("anna")).thenReturn(Optional.of(anna));
        when(encoder.matches("zle", "hash")).thenReturn(false);
        AuthService service = service();

        assertThatThrownBy(() -> service.login("anna", "zle")).isInstanceOf(AuthenticationFailedException.class);
        assertThatThrownBy(() -> service.login("anna", "zle")).isInstanceOf(AuthenticationFailedException.class);

        assertThatThrownBy(() -> service.login("anna", "dobre")).isInstanceOf(LoginBlockedException.class);
    }

    @Test
    void successClearsFailures() {
        Employee anna = new Employee("anna", "hash", "Anna", Role.SALES);
        when(repository.findByUsername("anna")).thenReturn(Optional.of(anna));
        when(encoder.matches("zle", "hash")).thenReturn(false);
        when(encoder.matches("dobre", "hash")).thenReturn(true);
        when(tokens.issue(anna)).thenReturn(new JwtTokenService.IssuedToken("jwt", NOW));
        AuthService service = service();

        assertThatThrownBy(() -> service.login("anna", "zle")).isInstanceOf(AuthenticationFailedException.class);
        service.login("anna", "dobre");

        assertThatThrownBy(() -> service.login("anna", "zle")).isInstanceOf(AuthenticationFailedException.class);
        ArgumentCaptor<Employee> issuedFor = ArgumentCaptor.forClass(Employee.class);
        verify(tokens).issue(issuedFor.capture());
        assertThat(issuedFor.getValue()).isSameAs(anna);
    }
}
