package pl.warstwa.api.infrastructure.persistence;

import org.springframework.data.jpa.repository.JpaRepository;
import pl.warstwa.api.domain.production.ProductionRun;

public interface ProductionRunRepository extends JpaRepository<ProductionRun, Long> {
}
