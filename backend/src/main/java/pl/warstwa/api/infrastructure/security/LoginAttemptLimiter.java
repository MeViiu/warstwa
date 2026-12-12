package pl.warstwa.api.infrastructure.security;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/** Blokuje logowanie na dany login po serii nieudanych prób (ochrona przed zgadywaniem haseł). */
public class LoginAttemptLimiter {

    private final int maxFailures;
    private final Duration lockout;
    private final Clock clock;
    private final Map<String, Attempts> attempts = new ConcurrentHashMap<>();

    public LoginAttemptLimiter(int maxFailures, Duration lockout, Clock clock) {
        this.maxFailures = maxFailures;
        this.lockout = lockout;
        this.clock = clock;
    }

    public boolean isLocked(String username) {
        Attempts current = attempts.get(key(username));
        return current != null && current.isLockedAt(clock.instant());
    }

    public void recordFailure(String username) {
        Instant now = clock.instant();
        attempts.compute(key(username), (ignored, current) -> {
            int previousFailures = current == null || current.lockExpiredAt(now) ? 0 : current.failures();
            int failures = previousFailures + 1;
            Instant lockedUntil = failures >= maxFailures ? now.plus(lockout) : null;
            return new Attempts(failures, lockedUntil);
        });
    }

    public void recordSuccess(String username) {
        attempts.remove(key(username));
    }

    private static String key(String username) {
        return username == null ? "" : username.trim().toLowerCase(Locale.ROOT);
    }

    private record Attempts(int failures, Instant lockedUntil) {

        boolean isLockedAt(Instant now) {
            return lockedUntil != null && now.isBefore(lockedUntil);
        }

        boolean lockExpiredAt(Instant now) {
            return lockedUntil != null && !now.isBefore(lockedUntil);
        }
    }
}
