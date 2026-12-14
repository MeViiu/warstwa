package pl.warstwa.api.application.quote;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import pl.warstwa.api.domain.quote.PricingSettings;
import pl.warstwa.api.domain.quote.PricingValues;
import pl.warstwa.api.infrastructure.persistence.PricingSettingsRepository;

import java.math.BigDecimal;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PricingServiceTest {

    @Mock
    private PricingSettingsRepository repository;

    @Test
    void firstUseCreatesDefaultPricing() {
        when(repository.findFirstByOrderByIdAsc()).thenReturn(Optional.empty());
        when(repository.save(any(PricingSettings.class))).thenAnswer(invocation -> invocation.getArgument(0));

        PricingValues values = new PricingService(repository).current();

        assertThat(values).isEqualTo(PricingValues.defaults());
        verify(repository).save(any(PricingSettings.class));
    }

    @Test
    void updateReplacesStoredValues() {
        PricingSettings stored = new PricingSettings(PricingValues.defaults());
        when(repository.findFirstByOrderByIdAsc()).thenReturn(Optional.of(stored));
        PricingValues defaults = PricingValues.defaults();
        PricingValues changed = new PricingValues(defaults.pricePerKg(), defaults.energyPricePerKwh(),
                defaults.printerPowerWatts(), defaults.machineRatePerHour(), defaults.labourRatePerHour(),
                defaults.labourMinutesPerOrder(), new BigDecimal("50"), defaults.minimumPrice(),
                defaults.gramsPerHour(), defaults.wastePercent(), 300, 300, 300, defaults.shippingPrices(),
                null, 5);

        PricingValues result = new PricingService(repository).update(changed);

        assertThat(result.marginPercent()).isEqualByComparingTo("50");
        assertThat(result.printerCount()).isEqualTo(5);
        assertThat(stored.values().buildX()).isEqualTo(300);
    }
}
