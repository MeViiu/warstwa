package pl.warstwa.api.application.common;

import org.springframework.transaction.annotation.Transactional;
import pl.warstwa.api.domain.common.InvalidOperationException;
import pl.warstwa.api.domain.common.NotFoundException;
import pl.warstwa.api.domain.common.SoftDeletableEntity;
import pl.warstwa.api.infrastructure.persistence.SoftDeletableRepository;

import java.time.Clock;
import java.util.List;

/**
 * Wspólna obsługa kosza dla wszystkich zasobów: lista aktywnych, kosz, przeniesienie do kosza,
 * przywrócenie i trwałe usunięcie (dozwolone tylko dla rekordu, który już jest w koszu).
 */
public abstract class SoftDeleteCrudService<T extends SoftDeletableEntity> {

    private final SoftDeletableRepository<T> repository;
    private final Clock clock;
    private final String entityLabel;

    protected SoftDeleteCrudService(SoftDeletableRepository<T> repository, Clock clock, String entityLabel) {
        this.repository = repository;
        this.clock = clock;
        this.entityLabel = entityLabel;
    }

    @Transactional(readOnly = true)
    public List<T> findActive() {
        return repository.findAllByDeletedAtIsNullOrderByIdAsc();
    }

    @Transactional(readOnly = true)
    public List<T> findTrash() {
        return repository.findAllByDeletedAtIsNotNullOrderByDeletedAtDesc();
    }

    @Transactional(readOnly = true)
    public T getActive(Long id) {
        return repository.findByIdAndDeletedAtIsNull(id).orElseThrow(() -> new NotFoundException(entityLabel, id));
    }

    @Transactional
    public void moveToTrash(Long id) {
        T entity = getActive(id);
        ensureCanBeTrashed(entity);
        entity.softDelete(clock);
    }

    /** Miejsce na regułę, która nie pozwala przenieść rekordu do kosza. */
    protected void ensureCanBeTrashed(T entity) {
    }

    @Transactional
    public T restore(Long id) {
        T entity = getAny(id);
        entity.restore();
        return entity;
    }

    @Transactional
    public void deletePermanently(Long id) {
        T entity = getAny(id);
        if (!entity.isDeleted()) {
            throw new InvalidOperationException("Najpierw przenieś rekord do kosza");
        }
        ensureNotReferenced(entity);
        repository.delete(entity);
        repository.flush();
    }

    /** Miejsce na sprawdzenie, czy trwale usuwany rekord nie jest używany przez inne dane. */
    protected void ensureNotReferenced(T entity) {
    }

    protected T getAny(Long id) {
        return repository.findById(id).orElseThrow(() -> new NotFoundException(entityLabel, id));
    }
}
