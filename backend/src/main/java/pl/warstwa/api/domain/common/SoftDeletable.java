package pl.warstwa.api.domain.common;

import java.time.Clock;
import java.time.Instant;

/** Rekord, który można przenieść do kosza i z niego przywrócić. */
public interface SoftDeletable {

    void softDelete(Clock clock);

    void restore();

    boolean isDeleted();

    Instant getDeletedAt();
}
