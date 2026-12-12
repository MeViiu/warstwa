package pl.warstwa.api.web.common;

import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import pl.warstwa.api.application.common.SoftDeleteCrudService;
import pl.warstwa.api.domain.common.SoftDeletableEntity;
import pl.warstwa.api.infrastructure.security.Roles;

import java.util.List;

/**
 * Endpointy kosza wspólne dla każdego zasobu:
 * <pre>
 * GET    /trash            zawartość kosza
 * DELETE /{id}             przeniesienie do kosza (soft delete)
 * POST   /{id}/restore     przywrócenie
 * DELETE /{id}/permanent   trwałe usunięcie (hard delete), tylko właściciel
 * </pre>
 */
public abstract class TrashableController<E extends SoftDeletableEntity, R> {

    protected abstract SoftDeleteCrudService<E> service();

    protected abstract R toResponse(E entity);

    @GetMapping("/trash")
    @PreAuthorize(Roles.TRASH)
    public List<R> trash() {
        return service().findTrash().stream().map(this::toResponse).toList();
    }

    @DeleteMapping("/{id}")
    @PreAuthorize(Roles.TRASH)
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void moveToTrash(@PathVariable Long id) {
        service().moveToTrash(id);
    }

    @PostMapping("/{id}/restore")
    @PreAuthorize(Roles.TRASH)
    public R restore(@PathVariable Long id) {
        return toResponse(service().restore(id));
    }

    @DeleteMapping("/{id}/permanent")
    @PreAuthorize(Roles.OWNER)
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deletePermanently(@PathVariable Long id) {
        service().deletePermanently(id);
    }
}
