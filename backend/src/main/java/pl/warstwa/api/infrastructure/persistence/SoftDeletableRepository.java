package pl.warstwa.api.infrastructure.persistence;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.repository.NoRepositoryBean;
import pl.warstwa.api.domain.common.SoftDeletableEntity;

import java.util.List;
import java.util.Optional;

/** Wspólne zapytania dla rekordów z koszem. Każde repozytorium encji z koszem dziedziczy po nim. */
@NoRepositoryBean
public interface SoftDeletableRepository<T extends SoftDeletableEntity> extends JpaRepository<T, Long> {

    List<T> findAllByDeletedAtIsNullOrderByIdAsc();

    List<T> findAllByDeletedAtIsNotNullOrderByDeletedAtDesc();

    Optional<T> findByIdAndDeletedAtIsNull(Long id);
}
