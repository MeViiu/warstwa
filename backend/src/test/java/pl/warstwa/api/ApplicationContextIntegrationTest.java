package pl.warstwa.api;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.ApplicationContext;

import java.time.Clock;

import static org.assertj.core.api.Assertions.assertThat;

class ApplicationContextIntegrationTest extends IntegrationTestBase {

    @Autowired
    private ApplicationContext context;

    @Test
    void contextStartsWithSystemClock() {
        assertThat(context.getBean(Clock.class)).isNotNull();
    }
}
