package pl.warstwa.api.web;

import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import pl.warstwa.api.IntegrationTestBase;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static pl.warstwa.api.domain.employee.Role.MANAGER;
import static pl.warstwa.api.domain.employee.Role.OPERATOR;
import static pl.warstwa.api.domain.employee.Role.OWNER;

class PrinterIntegrationTest extends IntegrationTestBase {

    @Autowired
    private JdbcTemplate jdbc;
    @Autowired
    private EntityManager entityManager;

    @Test
    void simulatedPrinterReportsAmsMatchedWithStock() throws Exception {
        postAs(OWNER, "/api/v1/materials", Map.of("kind", "FILAMENT", "name", "PETG niebieski", "material", "PETG",
                "colorHex", "#0A2CA5", "quantity", 220, "minQuantity", 300));
        long printerId = idFrom(postAs(OWNER, "/api/v1/printers", Map.of("name", "P-04", "model", "X1 Carbon",
                "connectionType", "SIMULATED")).andExpect(status().isCreated()));

        getAs(OPERATOR, "/api/v1/printers/" + printerId + "/status")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.ams.length()").value(4))
                .andExpect(jsonPath("$.ams[0].material").value("PETG"))
                .andExpect(jsonPath("$.ams[0].low").value(false))
                .andExpect(jsonPath("$.ams[0].stockFilamentName").value("PETG niebieski"))
                .andExpect(jsonPath("$.ams[0].stockFilamentGrams").value(220.0));
        getAs(OPERATOR, "/api/v1/printers/status").andExpect(jsonPath("$.length()").value(1));
    }

    @Test
    void accessCodeIsEncryptedAndNeverReturned() throws Exception {
        long printerId = idFrom(postAs(OWNER, "/api/v1/printers", Map.of("name", "P-01", "model", "P1S",
                "connectionType", "BAMBU_LAN", "host", "192.168.30.11", "serialNumber", "01P00A123",
                "accessCode", "87654321"))
                .andExpect(jsonPath("$.accessCodeSet").value(true))
                .andExpect(jsonPath("$.accessCode").doesNotExist()));
        entityManager.flush();

        String stored = jdbc.queryForObject("select access_code from produkcja.printers where id = ?", String.class, printerId);

        assertThat(stored).isNotBlank().doesNotContain("87654321");
    }

    @Test
    void onlyOwnerManagesPrinters() throws Exception {
        Map<String, Object> request = Map.of("name", "X", "model", "Y", "connectionType", "SIMULATED");

        postAs(OPERATOR, "/api/v1/printers", request).andExpect(status().isForbidden());
        postAs(MANAGER, "/api/v1/printers", request).andExpect(status().isForbidden());
        postAs(OWNER, "/api/v1/printers", request).andExpect(status().isCreated());
    }

    @Test
    void lanPrinterWithoutAddressIsRejected() throws Exception {
        postAs(OWNER, "/api/v1/printers", Map.of("name", "P-02", "model", "P1S", "connectionType", "BAMBU_LAN"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value("Połączenie LAN wymaga adresu IP, numeru seryjnego i kodu dostępu"));
    }

    @Test
    void editingWithoutAccessCodeKeepsStoredOne() throws Exception {
        long printerId = idFrom(postAs(OWNER, "/api/v1/printers", Map.of("name", "P-01", "model", "P1S",
                "connectionType", "BAMBU_LAN", "host", "192.168.30.11", "serialNumber", "01P00A123",
                "accessCode", "87654321")));

        putAs(OWNER, "/api/v1/printers/" + printerId, Map.of("name", "P-01b", "model", "P1S",
                "connectionType", "BAMBU_LAN", "host", "192.168.30.12", "serialNumber", "01P00A123"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("P-01b"))
                .andExpect(jsonPath("$.accessCodeSet").value(true));
    }

    @Test
    void lanPrinterOutsidePrinterNetworkIsReportedOffline() throws Exception {
        long printerId = idFrom(postAs(OWNER, "/api/v1/printers", Map.of("name", "P-09", "model", "A1 mini",
                "connectionType", "BAMBU_LAN", "host", "10.1.1.1", "serialNumber", "0300AA", "accessCode", "11112222")));

        getAs(OPERATOR, "/api/v1/printers/" + printerId + "/status").andExpect(jsonPath("$.state").value("OFFLINE"));
    }
}
