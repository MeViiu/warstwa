package pl.warstwa.api;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.test.context.ActiveProfiles;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import pl.warstwa.api.domain.inventory.Accessory;
import pl.warstwa.api.infrastructure.persistence.MaterialRepository;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Sprawdza mapowanie encji na prawdziwym PostgreSQL (schematy "produkcja" i "sprzedaz").
 * Wymaga Dockera; bez niego test jest pomijany.
 */
@SpringBootTest
@ActiveProfiles("test")
@Testcontainers(disabledWithoutDocker = true)
class PostgresContainerIT {

    @Container
    @ServiceConnection
    static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:16-alpine");

    @Autowired
    private MaterialRepository materials;

    @Test
    void storesMaterialInProductionSchema() {
        Accessory saved = materials.save(new Accessory("Magnes", "Montaż", BigDecimal.TEN, BigDecimal.ONE, null));

        assertThat(materials.findByIdAndDeletedAtIsNull(saved.getId())).isPresent();
    }
}
