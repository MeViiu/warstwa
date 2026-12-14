package pl.warstwa.api.application;

import org.junit.jupiter.api.Test;
import pl.warstwa.api.application.quote.ModelLinks;
import pl.warstwa.api.domain.common.NotFoundException;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Base64;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ModelLinksTest {

    private static final Instant NOW = Instant.parse("2026-11-07T10:00:00Z");

    private final MutableClock clock = new MutableClock(NOW);
    private final ModelLinks links = new ModelLinks(clock);

    @Test
    void linkLeadsToItsRequestForFifteenMinutes() {
        ModelLinks.Link link = links.create(42);

        assertThat(link.expiresAt()).isEqualTo(NOW.plus(Duration.ofMinutes(15)));
        assertThat(links.verify(link.token())).isEqualTo(42);
        clock.now = NOW.plus(Duration.ofMinutes(15));
        assertThat(links.verify(link.token())).isEqualTo(42);
        clock.now = NOW.plus(Duration.ofMinutes(15)).plusSeconds(1);
        assertThatThrownBy(() -> links.verify(link.token())).isInstanceOf(NotFoundException.class);
    }

    @Test
    void forgedOrForeignLinksAreRejected() {
        String token = links.create(42).token();
        String payload = token.substring(0, token.indexOf('.'));
        String signature = token.substring(token.indexOf('.') + 1);
        byte[] other = Base64.getUrlDecoder().decode(payload);
        other[7] = 43;
        String changedId = Base64.getUrlEncoder().withoutPadding().encodeToString(other) + "." + signature;

        assertThatThrownBy(() -> links.verify(changedId)).isInstanceOf(NotFoundException.class);
        assertThatThrownBy(() -> new ModelLinks(clock).verify(token)).isInstanceOf(NotFoundException.class);
        for (String bad : new String[]{null, "", ".", "abc", payload + ".", "." + signature, "!!.??",
                payload + "." + "a".repeat(300), "AAAA." + signature}) {
            assertThatThrownBy(() -> links.verify(bad)).as(String.valueOf(bad)).isInstanceOf(NotFoundException.class);
        }
    }

    private static final class MutableClock extends Clock {
        private Instant now;

        MutableClock(Instant now) {
            this.now = now;
        }

        @Override
        public ZoneOffset getZone() {
            return ZoneOffset.UTC;
        }

        @Override
        public Clock withZone(java.time.ZoneId zone) {
            return this;
        }

        @Override
        public Instant instant() {
            return now;
        }
    }
}
