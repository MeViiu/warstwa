package pl.warstwa.api.domain.common;

import jakarta.persistence.MappedSuperclass;

import java.time.Clock;
import java.time.Instant;

@MappedSuperclass
public abstract class SoftDeletableEntity extends BaseEntity implements SoftDeletable {

    private Instant deletedAt;

    @Override
    public void softDelete(Clock clock) {
        if (isDeleted()) {
            throw new InvalidOperationException("Rekord jest już w koszu");
        }
        deletedAt = Instant.now(clock);
    }

    @Override
    public void restore() {
        if (!isDeleted()) {
            throw new InvalidOperationException("Rekord nie jest w koszu");
        }
        deletedAt = null;
    }

    @Override
    public boolean isDeleted() {
        return deletedAt != null;
    }

    @Override
    public Instant getDeletedAt() {
        return deletedAt;
    }
}
