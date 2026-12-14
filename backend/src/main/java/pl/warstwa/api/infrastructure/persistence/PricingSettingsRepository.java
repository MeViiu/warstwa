package pl.warstwa.api.infrastructure.persistence;

import org.springframework.data.jpa.repository.JpaRepository;
import pl.warstwa.api.domain.quote.PricingSettings;

import java.util.Optional;

public interface PricingSettingsRepository extends JpaRepository<PricingSettings, Long> {

    Optional<PricingSettings> findFirstByOrderByIdAsc();
}
