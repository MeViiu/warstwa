package pl.warstwa.api;

import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

/**
 * Wspólna baza testów integracyjnych: pełny kontekst Springa i baza H2 w pamięci.
 * Każdy test działa w transakcji wycofywanej po zakończeniu, więc testy się nie widzą nawzajem.
 */
@SpringBootTest
@ActiveProfiles("test")
@Transactional
public abstract class IntegrationTestBase {
}
