package pl.warstwa.api.domain.common;

import org.junit.jupiter.api.Test;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class SoftDeletableEntityTest {

    private static final Instant NOW = Instant.parse("2026-11-03T10:15:00Z");
    private static final Clock CLOCK = Clock.fixed(NOW, ZoneOffset.UTC);

    private final SoftDeletable entity = new SoftDeletableEntity() {
    };

    @Test
    void newEntityIsNotDeleted() {
        assertThat(entity.isDeleted()).isFalse();
        assertThat(entity.getDeletedAt()).isNull();
    }

    @Test
    void softDeleteMovesToTrashWithTimestamp() {
        entity.softDelete(CLOCK);

        assertThat(entity.isDeleted()).isTrue();
        assertThat(entity.getDeletedAt()).isEqualTo(NOW);
    }

    @Test
    void cannotTrashTwice() {
        entity.softDelete(CLOCK);

        assertThatThrownBy(() -> entity.softDelete(CLOCK))
                .isInstanceOf(InvalidOperationException.class)
                .hasMessage("Rekord jest już w koszu");
    }

    @Test
    void restoreBringsEntityBack() {
        entity.softDelete(CLOCK);

        entity.restore();

        assertThat(entity.isDeleted()).isFalse();
        assertThat(entity.getDeletedAt()).isNull();
    }

    @Test
    void cannotRestoreEntityThatIsNotInTrash() {
        assertThatThrownBy(entity::restore)
                .isInstanceOf(InvalidOperationException.class)
                .hasMessage("Rekord nie jest w koszu");
    }
}
