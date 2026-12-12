package pl.warstwa.api.web;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.web.servlet.ResultActions;
import pl.warstwa.api.IntegrationTestBase;
import pl.warstwa.api.domain.employee.Employee;
import pl.warstwa.api.domain.employee.Role;
import pl.warstwa.api.infrastructure.persistence.EmployeeRepository;

import java.util.Map;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static pl.warstwa.api.domain.employee.Role.MANAGER;
import static pl.warstwa.api.domain.employee.Role.OWNER;

class SecurityIntegrationTest extends IntegrationTestBase {

    private static final String PASSWORD = "test-haslo-12345";

    @Autowired
    private EmployeeRepository employees;
    @Autowired
    private PasswordEncoder passwordEncoder;

    private void employee(String username, Role role) {
        employees.save(new Employee(username, passwordEncoder.encode(PASSWORD), "Test " + username, role));
    }

    private ResultActions login(String username, String password) throws Exception {
        return mvc.perform(withJson(post("/api/v1/auth/login"), Map.of("username", username, "password", password)));
    }

    @Test
    void loginReturnsWorkingToken() throws Exception {
        employee("ola.login", Role.MANAGER);

        String token = json(login("ola.login", PASSWORD)
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.role").value("MANAGER"))
                .andExpect(jsonPath("$.expiresAt").isNotEmpty()))
                .get("token").asText();

        mvc.perform(get("/api/v1/employees").header("Authorization", "Bearer " + token)).andExpect(status().isOk());
    }

    @Test
    void requestWithoutTokenIsRejected() throws Exception {
        mvc.perform(get("/api/v1/employees")).andExpect(status().isUnauthorized());
    }

    @Test
    void wrongPasswordAndUnknownUserLookTheSame() throws Exception {
        employee("ola.wrong", Role.SALES);

        login("ola.wrong", "zle-haslo-123456").andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.detail").value("Nieprawidłowy login lub hasło"));
        login("nie.istnieje", "zle-haslo-123456").andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.detail").value("Nieprawidłowy login lub hasło"));
    }

    @Test
    void repeatedFailuresBlockAccount() throws Exception {
        employee("ola.block", Role.SALES);
        for (int attempt = 0; attempt < 5; attempt++) {
            login("ola.block", "zle-haslo-123456").andExpect(status().isUnauthorized());
        }

        login("ola.block", PASSWORD).andExpect(status().isTooManyRequests());
    }

    @Test
    void forgedTokenIsRejected() throws Exception {
        String forged = "eyJhbGciOiJIUzI1NiJ9.eyJzdWIiOiJ3bGFzY2ljaWVsIiwicm9sZXMiOlsiT1dORVIiXX0.c2lnbmF0dXJh";

        mvc.perform(get("/api/v1/employees").header("Authorization", "Bearer " + forged))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void onlyOwnerManagesEmployees() throws Exception {
        Map<String, Object> request = Map.of("username", "nowy.pracownik", "fullName", "Nowy Pracownik",
                "role", "OPERATOR", "active", true, "password", "bezpieczne-haslo-1");

        postAs(MANAGER, "/api/v1/employees", request).andExpect(status().isForbidden());
        long id = idFrom(postAs(OWNER, "/api/v1/employees", request)
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.passwordHash").doesNotExist()));
        getAs(MANAGER, "/api/v1/employees").andExpect(status().isOk());
        deleteAs(MANAGER, "/api/v1/employees/" + id).andExpect(status().isForbidden());
        deleteAs(OWNER, "/api/v1/employees/" + id).andExpect(status().isNoContent());

        login("nowy.pracownik", "bezpieczne-haslo-1").andExpect(status().isUnauthorized());
    }

    @Test
    void lastActiveOwnerCannotBeTrashed() throws Exception {
        employee("jedyny.wlasciciel", Role.OWNER);
        long id = employees.findByUsername("jedyny.wlasciciel").orElseThrow().getId();

        deleteAs(OWNER, "/api/v1/employees/" + id).andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value("Musi zostać co najmniej jeden aktywny właściciel"));
    }
}
