package pl.warstwa.api.application.discount;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;
import pl.warstwa.api.domain.discount.DiscountCode;
import pl.warstwa.api.domain.discount.DiscountRejectedException;
import pl.warstwa.api.domain.discount.DiscountScope;
import pl.warstwa.api.domain.discount.DiscountTerms;
import pl.warstwa.api.domain.discount.DiscountType;
import pl.warstwa.api.infrastructure.persistence.DiscountCodeRepository;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class DiscountServiceTest {

    private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-11-13T12:00:00Z"), ZoneOffset.UTC);


    @Mock
    private DiscountCodeRepository repository;
    private DiscountService service;

    private DiscountTerms terms(String code) {
        return new DiscountTerms(code, null, DiscountType.PERCENT, BigDecimal.TEN, DiscountScope.ALL, null, 2,
                null, LocalDate.parse("2026-12-31"), true);
    }

    @BeforeEach
    void setUp() {
        service = new DiscountService(repository, CLOCK);
        when(repository.save(any())).thenAnswer(invocation -> invocation.getArgument(0));
    }

    @Test
    void codesAreUniqueOnCreateAndRename() {
        when(repository.existsByCode("ZAJETY")).thenReturn(true);
        assertThatThrownBy(() -> service.create(terms("ZAJETY"))).hasMessageContaining("już istnieje");
        assertThat(service.create(terms("NOWY")).getCode()).isEqualTo("NOWY");

        DiscountCode existing = new DiscountCode(terms("STARY"));
        when(repository.findByIdAndDeletedAtIsNull(1L)).thenReturn(Optional.of(existing));
        assertThatThrownBy(() -> service.update(1L, terms("ZAJETY"))).hasMessageContaining("już istnieje");
        assertThat(service.update(1L, terms("STARY")).getCode()).isEqualTo("STARY");
        verify(repository, never()).existsByCode("STARY");
        assertThat(service.update(1L, terms("INNY")).getCode()).isEqualTo("INNY");
    }

    @Test
    void redeemingCountsUseAndReleaseGivesItBack() {
        DiscountCode code = new DiscountCode(terms("WIOSNA"));
        when(repository.findForUpdateByCodeAndDeletedAtIsNull("WIOSNA")).thenReturn(Optional.of(code));
        when(repository.findByCodeAndDeletedAtIsNull("WIOSNA")).thenReturn(Optional.of(code));

        AppliedDiscount preview = service.preview(" wiosna ", DiscountScope.SHOP, new BigDecimal("50"));
        assertThat(preview.code()).isEqualTo("WIOSNA");
        assertThat(preview.amount()).isEqualByComparingTo("5");
        assertThat(code.getUsedCount()).isZero();
        AppliedDiscount used = service.redeem("wiosna", DiscountScope.SHOP, new BigDecimal("50")).orElseThrow();
        assertThat(used.code()).isEqualTo("WIOSNA");
        assertThat(used.amount()).isEqualByComparingTo("5");
        assertThat(code.getUsedCount()).isEqualTo(1);
        service.release(" wiosna");
        assertThat(code.getUsedCount()).isZero();

        assertThat(service.redeem(null, DiscountScope.SHOP, BigDecimal.TEN)).isEmpty();
        assertThat(service.redeem("  ", DiscountScope.SHOP, BigDecimal.TEN)).isEmpty();
        service.release(null);
        service.release(" ");
        verify(repository, never()).findForUpdateByCodeAndDeletedAtIsNull("");
        assertThatThrownBy(() -> service.redeem("BRAK", DiscountScope.SHOP, BigDecimal.TEN))
                .isInstanceOf(DiscountRejectedException.class).hasMessageContaining("Nie ma takiego");
        assertThatThrownBy(() -> service.preview("BRAK", DiscountScope.SHOP, BigDecimal.TEN))
                .isInstanceOf(DiscountRejectedException.class);
    }
}
