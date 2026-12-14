package pl.warstwa.api.application.quote;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pl.warstwa.api.domain.quote.PricingSettings;
import pl.warstwa.api.domain.quote.PricingValues;
import pl.warstwa.api.infrastructure.persistence.PricingSettingsRepository;

/** Cennik wydruków i dostawy. Przy pierwszym użyciu powstaje z wartości startowych. */
@Service
public class PricingService {

    private final PricingSettingsRepository repository;

    public PricingService(PricingSettingsRepository repository) {
        this.repository = repository;
    }

    @Transactional
    public PricingValues current() {
        return settings().values();
    }

    @Transactional
    public PricingValues update(PricingValues values) {
        PricingSettings settings = settings();
        settings.apply(values);
        return settings.values();
    }

    private PricingSettings settings() {
        return repository.findFirstByOrderByIdAsc()
                .orElseGet(() -> repository.save(new PricingSettings(PricingValues.defaults())));
    }
}
