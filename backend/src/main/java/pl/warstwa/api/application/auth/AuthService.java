package pl.warstwa.api.application.auth;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pl.warstwa.api.domain.employee.Employee;
import pl.warstwa.api.infrastructure.persistence.EmployeeRepository;
import pl.warstwa.api.infrastructure.security.JwtTokenService;
import pl.warstwa.api.infrastructure.security.LoginAttemptLimiter;

import java.util.Optional;

@Service
public class AuthService {

    private final EmployeeRepository employees;
    private final PasswordEncoder passwordEncoder;
    private final JwtTokenService tokenService;
    private final LoginAttemptLimiter limiter;
    /** Sprawdzanie hasła także dla nieistniejącego loginu wyrównuje czas odpowiedzi i nie zdradza, które loginy istnieją. */
    private final String dummyHash;

    public AuthService(EmployeeRepository employees, PasswordEncoder passwordEncoder,
                       JwtTokenService tokenService, LoginAttemptLimiter limiter) {
        this.employees = employees;
        this.passwordEncoder = passwordEncoder;
        this.tokenService = tokenService;
        this.limiter = limiter;
        this.dummyHash = passwordEncoder.encode("warstwa-timing-equalizer");
    }

    @Transactional(readOnly = true)
    public LoginResult login(String username, String password) {
        if (limiter.isLocked(username)) {
            throw new LoginBlockedException();
        }
        Optional<Employee> found = employees.findByUsername(username);
        boolean passwordMatches = passwordEncoder.matches(password, found.map(Employee::getPasswordHash).orElse(dummyHash));
        if (found.isEmpty() || !passwordMatches || !found.get().canLogIn()) {
            limiter.recordFailure(username);
            throw new AuthenticationFailedException();
        }
        Employee employee = found.get();
        limiter.recordSuccess(username);
        JwtTokenService.IssuedToken token = tokenService.issue(employee);
        return new LoginResult(token.value(), token.expiresAt(), employee.getUsername(), employee.getFullName(), employee.getRole());
    }
}
