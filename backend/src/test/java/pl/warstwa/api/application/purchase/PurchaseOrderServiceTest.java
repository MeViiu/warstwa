package pl.warstwa.api.application.purchase;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import pl.warstwa.api.application.inventory.MaterialService;
import pl.warstwa.api.domain.common.InvalidOperationException;
import pl.warstwa.api.domain.inventory.Accessory;
import pl.warstwa.api.domain.purchase.PurchaseOrder;
import pl.warstwa.api.domain.purchase.PurchaseOrderStatus;
import pl.warstwa.api.domain.purchase.ReorderPlanner;
import pl.warstwa.api.domain.purchase.Supplier;
import pl.warstwa.api.infrastructure.persistence.PurchaseOrderRepository;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PurchaseOrderServiceTest {

    private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-11-03T12:00:00Z"), ZoneOffset.UTC);

    @Mock
    private PurchaseOrderRepository repository;
    @Mock
    private SupplierService suppliers;
    @Mock
    private MaterialService materials;

    private final Supplier supplier = new Supplier("Dostawca", null, null, null);
    private final Accessory lowMagnets = new Accessory("Magnes", "Montaż", new BigDecimal("10"), new BigDecimal("40"), null);

    private PurchaseOrderService service() {
        return new PurchaseOrderService(repository, suppliers, materials, new ReorderPlanner(), CLOCK);
    }

    @Test
    void draftContainsRequestedLines() {
        when(suppliers.getActive(1L)).thenReturn(supplier);
        when(materials.getActive(2L)).thenReturn(lowMagnets);
        when(repository.count()).thenReturn(6L);
        when(repository.save(any(PurchaseOrder.class))).thenAnswer(invocation -> invocation.getArgument(0));

        PurchaseOrder order = service().createDraft(new PurchaseOrderCommand(1L,
                List.of(new PurchaseOrderCommand.Line(2L, new BigDecimal("30"), new BigDecimal("0.5")))));

        assertThat(order.getNumber()).isEqualTo("Z-2611-0007");
        assertThat(order.getStatus()).isEqualTo(PurchaseOrderStatus.DRAFT);
        assertThat(order.getLines()).hasSize(1);
    }

    @Test
    void draftWithoutLinesIsRejected() {
        assertThatThrownBy(() -> service().createDraft(new PurchaseOrderCommand(1L, List.of())))
                .isInstanceOf(InvalidOperationException.class)
                .hasMessage("Zamówienie musi mieć co najmniej jedną pozycję");
        assertThatThrownBy(() -> service().createDraft(new PurchaseOrderCommand(1L, null)))
                .isInstanceOf(InvalidOperationException.class);
        verify(repository, never()).save(any());
    }

    @Test
    void suggestionsAreBuiltFromActiveMaterials() {
        when(materials.findActive()).thenReturn(List.of(lowMagnets));

        assertThat(service().suggestions()).singleElement()
                .satisfies(suggestion -> assertThat(suggestion.quantity()).isEqualByComparingTo("70"));
    }

    @Test
    void draftFromSuggestionsOrdersEverythingBelowThreshold() {
        when(materials.findActive()).thenReturn(List.of(lowMagnets));
        when(suppliers.getActive(1L)).thenReturn(supplier);
        when(repository.save(any(PurchaseOrder.class))).thenAnswer(invocation -> invocation.getArgument(0));

        PurchaseOrder order = service().createFromSuggestions(1L);

        assertThat(order.getLines()).hasSize(1);
        assertThat(order.getLines().get(0).getQuantity()).isEqualByComparingTo("70");
    }

    @Test
    void noSuggestionsMeansNothingToOrder() {
        when(materials.findActive()).thenReturn(List.of(
                new Accessory("Kółko", "Montaż", new BigDecimal("100"), new BigDecimal("40"), null)));

        assertThatThrownBy(() -> service().createFromSuggestions(1L))
                .isInstanceOf(InvalidOperationException.class)
                .hasMessage("Żaden materiał nie jest poniżej progu, nie ma czego domawiać");
    }

    @Test
    void fullCycleOrdersThenReceivesAndRestocks() {
        PurchaseOrder order = new PurchaseOrder("Z-1", supplier);
        order.addLine(lowMagnets, new BigDecimal("70"), null);
        when(repository.findByIdAndDeletedAtIsNull(1L)).thenReturn(Optional.of(order));

        service().changeStatus(1L, PurchaseOrderStatus.ORDERED, "magazyn");
        assertThat(order.getStatus()).isEqualTo(PurchaseOrderStatus.ORDERED);
        service().changeStatus(1L, PurchaseOrderStatus.RECEIVED, "magazyn");

        assertThat(order.getStatus()).isEqualTo(PurchaseOrderStatus.RECEIVED);
        assertThat(order.getReceivedBy()).isEqualTo("magazyn");
        assertThat(lowMagnets.getQuantity()).isEqualByComparingTo("80");
    }

    @Test
    void orderCanBeCancelledButNotReturnedToDraft() {
        PurchaseOrder order = new PurchaseOrder("Z-1", supplier);
        when(repository.findByIdAndDeletedAtIsNull(1L)).thenReturn(Optional.of(order));

        assertThatThrownBy(() -> service().changeStatus(1L, PurchaseOrderStatus.DRAFT, "x"))
                .isInstanceOf(InvalidOperationException.class)
                .hasMessage("Nie można wrócić do szkicu");
        service().changeStatus(1L, PurchaseOrderStatus.CANCELLED, "x");
        assertThat(order.getStatus()).isEqualTo(PurchaseOrderStatus.CANCELLED);
    }

    @Test
    void countsOrdersAwaitingDelivery() {
        when(repository.countByStatusAndDeletedAtIsNull(PurchaseOrderStatus.ORDERED)).thenReturn(3L);

        assertThat(service().countAwaitingDelivery()).isEqualTo(3L);
    }
}
