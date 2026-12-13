package pl.warstwa.api.domain.purchase;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import pl.warstwa.api.domain.common.InvalidOperationException;
import pl.warstwa.api.domain.inventory.Accessory;
import pl.warstwa.api.domain.inventory.Filament;
import pl.warstwa.api.domain.inventory.FilamentMaterial;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class PurchaseOrderTest {

    private static final Instant NOW = Instant.parse("2026-11-04T12:00:00Z");
    private static final Clock CLOCK = Clock.fixed(NOW, ZoneOffset.UTC);

    private Filament gold;
    private Accessory rings;
    private PurchaseOrder order;

    @BeforeEach
    void setUp() {
        gold = new Filament("PLA złoty", FilamentMaterial.PLA, "#C9A227", new BigDecimal("48"), new BigDecimal("300"), null);
        rings = new Accessory("Kółko 25 mm", null, new BigDecimal("37"), new BigDecimal("50"), null);
        order = new PurchaseOrder("Z-2611-0001", new Supplier("Hurtownia", "h@example.com", null, null));
    }

    @Test
    void receivingDeliveryRestocksEveryLine() {
        order.addLine(gold, new BigDecimal("1000"), new BigDecimal("0.09"));
        order.addLine(rings, new BigDecimal("100"), new BigDecimal("0.35"));

        order.markOrdered(CLOCK);
        order.receive(CLOCK, "magazyn");

        assertThat(gold.getQuantity()).isEqualByComparingTo("1048");
        assertThat(rings.getQuantity()).isEqualByComparingTo("137");
        assertThat(order.getStatus()).isEqualTo(PurchaseOrderStatus.RECEIVED);
        assertThat(order.getOrderedAt()).isEqualTo(NOW);
        assertThat(order.getReceivedAt()).isEqualTo(NOW);
        assertThat(order.getReceivedBy()).isEqualTo("magazyn");
        assertThat(order.total()).isEqualByComparingTo("125");
    }

    @Test
    void draftCannotBeReceivedWithoutOrdering() {
        order.addLine(gold, new BigDecimal("1000"), null);

        assertThatThrownBy(() -> order.receive(CLOCK, "magazyn")).isInstanceOf(InvalidOperationException.class);
        assertThat(gold.getQuantity()).isEqualByComparingTo("48");
    }

    @Test
    void emptyOrderCannotBeSent() {
        assertThatThrownBy(() -> order.markOrdered(CLOCK))
                .isInstanceOf(InvalidOperationException.class)
                .hasMessage("Nie można zamówić pustego zamówienia");
    }

    @Test
    void linesCanChangeOnlyInDraft() {
        order.addLine(gold, new BigDecimal("1000"), null);
        order.markOrdered(CLOCK);

        assertThatThrownBy(() -> order.addLine(rings, BigDecimal.TEN, null)).isInstanceOf(InvalidOperationException.class);
    }

    @Test
    void lineRules() {
        assertThatThrownBy(() -> order.addLine(rings, new BigDecimal("1.5"), null))
                .hasMessage("Kółko 25 mm zamawiamy w całych sztukach");
        assertThatThrownBy(() -> order.addLine(gold, BigDecimal.ZERO, null)).isInstanceOf(InvalidOperationException.class);
        assertThatThrownBy(() -> order.addLine(gold, BigDecimal.ONE, new BigDecimal("-1"))).isInstanceOf(InvalidOperationException.class);
        order.addLine(gold, new BigDecimal("500.5"), null);
        assertThatThrownBy(() -> order.addLine(gold, BigDecimal.ONE, null)).hasMessageContaining("już w zamówieniu");
        assertThat(order.total()).isEqualByComparingTo("0");
    }

    @Test
    void cancelledDeliveryDoesNotChangeStock() {
        order.addLine(gold, new BigDecimal("1000"), null);
        order.markOrdered(CLOCK);

        order.cancel();

        assertThat(order.getStatus()).isEqualTo(PurchaseOrderStatus.CANCELLED);
        assertThat(gold.getQuantity()).isEqualByComparingTo("48");
        assertThatThrownBy(() -> order.receive(CLOCK, "magazyn")).isInstanceOf(InvalidOperationException.class);
    }

    @Test
    void orderNeedsSupplier() {
        assertThatThrownBy(() -> new PurchaseOrder("Z-1", null)).isInstanceOf(InvalidOperationException.class);
        assertThatThrownBy(() -> new Supplier(" ", null, null, null)).isInstanceOf(InvalidOperationException.class);
    }

    @Test
    void supplierStoresTrimmedOptionalData() {
        Supplier supplier = new Supplier(" Hurtownia ", " ", " +48 600 ", " notatka ");

        assertThat(supplier.getName()).isEqualTo("Hurtownia");
        assertThat(supplier.getEmail()).isNull();
        assertThat(supplier.getPhone()).isEqualTo("+48 600");
        assertThat(supplier.getNote()).isEqualTo("notatka");
    }

    @ParameterizedTest
    @CsvSource({
            "DRAFT, ORDERED, true",
            "DRAFT, CANCELLED, true",
            "DRAFT, RECEIVED, false",
            "ORDERED, RECEIVED, true",
            "ORDERED, CANCELLED, true",
            "ORDERED, DRAFT, false",
            "RECEIVED, CANCELLED, false",
            "CANCELLED, ORDERED, false"
    })
    void statusTransitions(PurchaseOrderStatus from, PurchaseOrderStatus to, boolean allowed) {
        assertThat(from.canTransitionTo(to)).isEqualTo(allowed);
    }

    @Test
    void plannerSuggestsMaterialsBelowThresholdUpToDoubleThreshold() {
        Accessory magnets = new Accessory("Magnes", null, new BigDecimal("120"), new BigDecimal("40"), null);
        Filament trashed = new Filament("PETG szary", FilamentMaterial.PETG, "#888888", BigDecimal.ONE, new BigDecimal("300"), null);
        trashed.softDelete(CLOCK);

        List<ReorderPlanner.ReorderSuggestion> suggestions = new ReorderPlanner().suggest(List.of(rings, magnets, gold, trashed));

        assertThat(suggestions).extracting(suggestion -> suggestion.material().getName())
                .containsExactly("Kółko 25 mm", "PLA złoty");
        assertThat(suggestions).extracting(ReorderPlanner.ReorderSuggestion::quantity)
                .usingElementComparator(BigDecimal::compareTo)
                .containsExactly(new BigDecimal("63"), new BigDecimal("552"));
    }

    @Test
    void suggestedQuantityIsRoundedUp() {
        Filament almostFull = new Filament("PLA", FilamentMaterial.PLA, "#000000", new BigDecimal("299.4"), new BigDecimal("300"), null);

        assertThat(ReorderPlanner.suggestedQuantity(almostFull)).isEqualByComparingTo("301");
    }
}
