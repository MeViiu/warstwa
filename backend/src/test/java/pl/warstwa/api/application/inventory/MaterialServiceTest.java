package pl.warstwa.api.application.inventory;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import pl.warstwa.api.domain.common.InvalidOperationException;
import pl.warstwa.api.domain.inventory.Accessory;
import pl.warstwa.api.domain.inventory.ProductionMaterial;
import pl.warstwa.api.infrastructure.persistence.MaterialRepository;
import pl.warstwa.api.infrastructure.persistence.UsageRepository;

import java.math.BigDecimal;
import java.time.Clock;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.never;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class MaterialServiceTest {

    @Mock
    private MaterialRepository repository;
    @Mock
    private UsageRepository usage;

    private MaterialService service() {
        return new MaterialService(repository, usage, Clock.systemUTC());
    }

    private static Accessory magnets(String quantity, String min) {
        return new Accessory("Magnes", "Montaż", new BigDecimal(quantity), new BigDecimal(min), null);
    }

    @Test
    void createSavesWhatTheDraftBuilds() {
        Accessory built = magnets("10", "2");
        MaterialDraft draft = new MaterialDraft() {
            @Override
            public ProductionMaterial create() {
                return built;
            }

            @Override
            public void applyTo(ProductionMaterial material) {
            }
        };
        when(repository.save(built)).thenReturn(built);

        assertThat(service().create(draft)).isSameAs(built);
        verify(repository).save(built);
    }

    @Test
    void updateLetsDraftChangeActiveMaterial() {
        Accessory material = magnets("10", "2");
        when(repository.findByIdAndDeletedAtIsNull(3L)).thenReturn(Optional.of(material));
        MaterialDraft draft = new MaterialDraft() {
            @Override
            public ProductionMaterial create() {
                throw new UnsupportedOperationException();
            }

            @Override
            public void applyTo(ProductionMaterial target) {
                target.updateDetails("Nowa nazwa", BigDecimal.ONE, "C3");
            }
        };

        ProductionMaterial updated = service().update(3L, draft);

        assertThat(updated.getName()).isEqualTo("Nowa nazwa");
        assertThat(updated.getLocation()).isEqualTo("C3");
    }

    @Test
    void restockAddsToQuantity() {
        Accessory material = magnets("10", "2");
        when(repository.findByIdAndDeletedAtIsNull(3L)).thenReturn(Optional.of(material));

        assertThat(service().restock(3L, new BigDecimal("5")).getQuantity()).isEqualByComparingTo("15");
    }

    @Test
    void countCorrectionReplacesQuantity() {
        Accessory material = magnets("10", "2");
        when(repository.findByIdAndDeletedAtIsNull(3L)).thenReturn(Optional.of(material));

        assertThat(service().correctAfterCount(3L, new BigDecimal("7")).getQuantity()).isEqualByComparingTo("7");
    }

    @Test
    void lowStockListContainsOnlyMaterialsBelowMinimum() {
        Accessory low = magnets("1", "2");
        Accessory atMinimum = magnets("2", "2");
        Accessory fine = magnets("20", "2");
        when(repository.findAllByDeletedAtIsNullOrderByIdAsc()).thenReturn(List.of(low, atMinimum, fine));

        assertThat(service().findLowStock()).containsExactly(low);
    }

    @Test
    void materialUsedInRecipeCannotBeDeletedPermanently() {
        Accessory material = magnets("10", "2");
        material.softDelete(Clock.systemUTC());
        when(repository.findById(3L)).thenReturn(Optional.of(material));
        when(usage.isMaterialUsedInRecipe(any())).thenReturn(true);

        assertThatThrownBy(() -> service().deletePermanently(3L))
                .isInstanceOf(InvalidOperationException.class)
                .hasMessage("Materiał Magnes jest używany w recepturze. Najpierw usuń go z receptury.");
        verify(repository, never()).delete(material);
    }

    @Test
    void unusedTrashedMaterialCanBeDeletedPermanently() {
        Accessory material = magnets("10", "2");
        material.softDelete(Clock.systemUTC());
        when(repository.findById(3L)).thenReturn(Optional.of(material));
        when(usage.isMaterialUsedInRecipe(any())).thenReturn(false);

        service().deletePermanently(3L);

        verify(repository).delete(material);
    }

    @Test
    void materialInPurchaseOrderCannotBeDeletedPermanently() {
        Accessory material = magnets("10", "2");
        material.softDelete(Clock.systemUTC());
        when(repository.findById(3L)).thenReturn(Optional.of(material));
        when(usage.isMaterialUsedInPurchaseOrder(any())).thenReturn(true);

        assertThatThrownBy(() -> service().deletePermanently(3L))
                .isInstanceOf(InvalidOperationException.class)
                .hasMessage("Materiał Magnes występuje w zamówieniu u dostawcy i nie może zostać trwale usunięty");
        verify(repository, never()).delete(material);
    }
}
