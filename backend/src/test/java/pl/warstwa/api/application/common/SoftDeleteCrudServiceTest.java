package pl.warstwa.api.application.common;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import pl.warstwa.api.domain.common.InvalidOperationException;
import pl.warstwa.api.domain.common.NotFoundException;
import pl.warstwa.api.domain.common.SoftDeletableEntity;
import pl.warstwa.api.infrastructure.persistence.SoftDeletableRepository;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** Wspólne reguły kosza sprawdzone na prostym zasobie testowym. */
@ExtendWith(MockitoExtension.class)
class SoftDeleteCrudServiceTest {

    private static final Instant NOW = Instant.parse("2026-11-03T12:00:00Z");

    @Mock
    private SoftDeletableRepository<Note> repository;

    private final Clock clock = Clock.fixed(NOW, ZoneOffset.UTC);

    private TestService service() {
        return new TestService(repository, clock);
    }

    @Test
    void moveToTrashMarksActiveRecord() {
        Note note = new Note();
        when(repository.findByIdAndDeletedAtIsNull(7L)).thenReturn(Optional.of(note));

        service().moveToTrash(7L);

        assertThat(note.getDeletedAt()).isEqualTo(NOW);
    }

    @Test
    void missingRecordGivesNotFound() {
        when(repository.findByIdAndDeletedAtIsNull(7L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service().moveToTrash(7L))
                .isInstanceOf(NotFoundException.class)
                .hasMessage("Notatka o id 7 nie istnieje");
    }

    @Test
    void trashRuleCanBlockMoveToTrash() {
        Note note = new Note();
        when(repository.findByIdAndDeletedAtIsNull(7L)).thenReturn(Optional.of(note));
        TestService blocking = new TestService(repository, clock) {
            @Override
            protected void ensureCanBeTrashed(Note entity) {
                throw new InvalidOperationException("Zablokowane");
            }
        };

        assertThatThrownBy(() -> blocking.moveToTrash(7L)).hasMessage("Zablokowane");
        assertThat(note.isDeleted()).isFalse();
    }

    @Test
    void restoreBringsRecordBack() {
        Note note = new Note();
        note.softDelete(clock);
        when(repository.findById(7L)).thenReturn(Optional.of(note));

        assertThat(service().restore(7L).isDeleted()).isFalse();
    }

    @Test
    void permanentDeleteRequiresRecordInTrash() {
        Note note = new Note();
        when(repository.findById(7L)).thenReturn(Optional.of(note));

        assertThatThrownBy(() -> service().deletePermanently(7L))
                .isInstanceOf(InvalidOperationException.class)
                .hasMessage("Najpierw przenieś rekord do kosza");
        verify(repository, never()).delete(note);
    }

    @Test
    void permanentDeleteRemovesTrashedRecord() {
        Note note = new Note();
        note.softDelete(clock);
        when(repository.findById(7L)).thenReturn(Optional.of(note));

        service().deletePermanently(7L);

        var order = inOrder(repository);
        order.verify(repository).delete(note);
        order.verify(repository).flush();
    }

    @Test
    void listsDelegateToRepository() {
        Note active = new Note();
        Note trashed = new Note();
        when(repository.findAllByDeletedAtIsNullOrderByIdAsc()).thenReturn(List.of(active));
        when(repository.findAllByDeletedAtIsNotNullOrderByDeletedAtDesc()).thenReturn(List.of(trashed));

        assertThat(service().findActive()).containsExactly(active);
        assertThat(service().findTrash()).containsExactly(trashed);
    }

    static class Note extends SoftDeletableEntity {
    }

    static class TestService extends SoftDeleteCrudService<Note> {

        TestService(SoftDeletableRepository<Note> repository, Clock clock) {
            super(repository, clock, "Notatka");
        }
    }
}
