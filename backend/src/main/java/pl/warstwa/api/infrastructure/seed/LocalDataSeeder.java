package pl.warstwa.api.infrastructure.seed;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import pl.warstwa.api.domain.employee.Employee;
import pl.warstwa.api.domain.employee.Role;
import pl.warstwa.api.infrastructure.persistence.EmployeeRepository;

/** Wypełnia pustą bazę przykładowymi danymi przy pierwszym uruchomieniu w profilu "local". */
@Component
@ConditionalOnProperty(prefix = "warstwa.seed", name = "enabled", havingValue = "true")
public class LocalDataSeeder implements ApplicationRunner {

    private final SeedProperties properties;
    private final PasswordEncoder passwordEncoder;
    private final EmployeeRepository employees;

    public LocalDataSeeder(SeedProperties properties, PasswordEncoder passwordEncoder, EmployeeRepository employees) {
        this.properties = properties;
        this.passwordEncoder = passwordEncoder;
        this.employees = employees;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (employees.count() > 0) {
            return;
        }
        seedEmployees();
    }

    private void seedEmployees() {
        String hash = passwordEncoder.encode(properties.defaultPassword());
        employees.save(new Employee("wlasciciel", hash, "Właściciel Sklepu", Role.OWNER));
        employees.save(new Employee("kierownik", hash, "Kierownik Produkcji", Role.MANAGER));
        employees.save(new Employee("operator", hash, "Operator Druku", Role.OPERATOR));
        employees.save(new Employee("magazyn", hash, "Magazynier", Role.WAREHOUSE));
        employees.save(new Employee("sprzedaz", hash, "Sprzedawca", Role.SALES));
    }
}
