package pl.warstwa.api.infrastructure.security;

import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;

import static org.assertj.core.api.Assertions.assertThat;

class LoginAttemptLimiterTest {

    private final MutableClock clock = new MutableClock(Instant.parse("2026-11-03T10:00:00Z"));
    private final LoginAttemptLimiter limiter = new LoginAttemptLimiter(3, Duration.ofMinutes(15), clock);

    @Test
    void locksAfterMaxFailures() {
        limiter.recordFailure("anna");
        limiter.recordFailure("anna");
        assertThat(limiter.isLocked("anna")).isFalse();

        limiter.recordFailure("anna");

        assertThat(limiter.isLocked("anna")).isTrue();
    }

    @Test
    void lockIsCaseInsensitiveAndPerUser() {
        limiter.recordFailure("Anna");
        limiter.recordFailure(" anna ");
        limiter.recordFailure("ANNA");

        assertThat(limiter.isLocked("anna")).isTrue();
        assertThat(limiter.isLocked("piotr")).isFalse();
    }

    @Test
    void lockExpiresAfterLockoutAndCounterStartsAgain() {
        limiter.recordFailure("anna");
        limiter.recordFailure("anna");
        limiter.recordFailure("anna");

        clock.advance(Duration.ofMinutes(14).plusSeconds(59));
        assertThat(limiter.isLocked("anna")).isTrue();

        clock.advance(Duration.ofSeconds(1));
        assertThat(limiter.isLocked("anna")).isFalse();

        limiter.recordFailure("anna");
        assertThat(limiter.isLocked("anna")).isFalse();
    }

    @Test
    void successResetsCounter() {
        limiter.recordFailure("anna");
        limiter.recordFailure("anna");

        limiter.recordSuccess("anna");
        limiter.recordFailure("anna");

        assertThat(limiter.isLocked("anna")).isFalse();
    }

    @Test
    void handlesMissingUsername() {
        limiter.recordFailure(null);

        assertThat(limiter.isLocked(null)).isFalse();
    }

    static final class MutableClock extends Clock {

        private Instant now;

        MutableClock(Instant now) {
            this.now = now;
        }

        void advance(Duration duration) {
            now = now.plus(duration);
        }

        @Override
        public ZoneId getZone() {
            return ZoneOffset.UTC;
        }

        @Override
        public Clock withZone(ZoneId zone) {
            return this;
        }

        @Override
        public Instant instant() {
            return now;
        }
    }
}
