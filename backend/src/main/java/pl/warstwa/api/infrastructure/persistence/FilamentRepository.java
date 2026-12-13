package pl.warstwa.api.infrastructure.persistence;

import org.springframework.data.jpa.repository.JpaRepository;
import pl.warstwa.api.domain.inventory.Filament;

import java.util.List;

public interface FilamentRepository extends JpaRepository<Filament, Long> {

    List<Filament> findAllByDeletedAtIsNull();
}
