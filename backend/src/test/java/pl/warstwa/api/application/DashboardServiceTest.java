package pl.warstwa.api.application;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import pl.warstwa.api.application.dashboard.Alert;
import pl.warstwa.api.application.dashboard.Dashboard;
import pl.warstwa.api.application.dashboard.DashboardService;
import pl.warstwa.api.application.inventory.MaterialService;
import pl.warstwa.api.application.order.OrderService;
import pl.warstwa.api.application.printer.PrinterService;
import pl.warstwa.api.application.printer.PrinterStatus;
import pl.warstwa.api.application.purchase.PurchaseOrderService;
import pl.warstwa.api.application.quote.PrintRequestService;
import pl.warstwa.api.domain.employee.Role;
import pl.warstwa.api.domain.inventory.Filament;
import pl.warstwa.api.domain.inventory.FilamentMaterial;
import pl.warstwa.api.domain.inventory.Product;
import pl.warstwa.api.domain.order.CustomerOrder;
import pl.warstwa.api.domain.order.OrderStatus;
import pl.warstwa.api.domain.printer.AmsSlot;
import pl.warstwa.api.domain.printer.ConnectionType;
import pl.warstwa.api.domain.printer.Printer;
import pl.warstwa.api.domain.printer.PrinterSnapshot;
import pl.warstwa.api.domain.printer.PrinterState;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class DashboardServiceTest {

    private static final Instant NOW = Instant.parse("2026-11-04T12:00:00Z");

    private final OrderService orders = mock(OrderService.class);
    private final MaterialService materials = mock(MaterialService.class);
    private final PrinterService printers = mock(PrinterService.class);
    private final PurchaseOrderService purchaseOrders = mock(PurchaseOrderService.class);
    private final PrintRequestService printRequests = mock(PrintRequestService.class);
    private final DashboardService service = new DashboardService(orders, materials, printers, purchaseOrders, printRequests,
            Clock.fixed(NOW, ZoneOffset.UTC));

    @BeforeEach
    void setUp() {
        Product keyring = new Product("BRL", "Brelok", new BigDecimal("15"), new BigDecimal("50"), BigDecimal.ONE, null);
        CustomerOrder fresh = new CustomerOrder("W-1", "Anna", "a@b.pl", "sklep WWW");
        fresh.addItem(keyring, 2);
        CustomerOrder shipped = new CustomerOrder("W-2", "Piotr", "p@b.pl", "sprzedaz");
        shipped.addItem(keyring, 1);
        shipped.changeStatus(OrderStatus.PAID, "sprzedaz");
        shipped.changeStatus(OrderStatus.SHIPPED, "magazyn");
        when(orders.findActive()).thenReturn(List.of(fresh, shipped));

        Printer running = new Printer("P-04", "X1C", ConnectionType.SIMULATED);
        Printer broken = new Printer("P-02", "P1S", ConnectionType.SIMULATED);
        Printer offline = new Printer("P-09", "A1", ConnectionType.BAMBU_LAN);
        when(printers.statusOfAll()).thenReturn(List.of(
                status(running, PrinterState.RUNNING, new AmsSlot(0, 0, "PETG", "0A2CA5FF", 12, true)),
                status(broken, PrinterState.FAILED),
                status(offline, PrinterState.OFFLINE)));

        Filament gold = new Filament("PLA złoty", FilamentMaterial.PLA, "#C9A227", new BigDecimal("48"), new BigDecimal("300"), null);
        when(materials.findLowStock()).thenReturn(List.of(gold));
        when(purchaseOrders.countAwaitingDelivery()).thenReturn(1L);
        when(printRequests.countAwaitingReview()).thenReturn(2L);
    }

    private static PrinterStatus status(Printer printer, PrinterState state, AmsSlot... slots) {
        PrinterSnapshot snapshot = new PrinterSnapshot(state, null, 0, 0, 0, 0, 0, 0, List.of(slots), NOW);
        return new PrinterStatus(printer, snapshot, List.of());
    }

    @Test
    void ownerSeesEverythingWithMostUrgentAlertsFirst() {
        Dashboard dashboard = service.build(Role.OWNER);

        assertThat(dashboard.ordersToHandle()).isEqualTo(1);
        assertThat(dashboard.printersRunning()).isEqualTo(1);
        assertThat(dashboard.printersTotal()).isEqualTo(3);
        assertThat(dashboard.lowMaterials()).isEqualTo(1);
        assertThat(dashboard.alerts()).extracting(Alert::severity).isSortedAccordingTo(Enum::compareTo);
        assertThat(dashboard.alerts()).extracting(Alert::message).containsExactly(
                "Drukarka P-02: błąd wydruku",
                "Drukarka P-04, AMS slot 1: PETG, zostało 12%",
                "Drukarka P-09 nie odpowiada",
                "Mało: PLA złoty (48 g, próg 300 g)",
                "Nowe zamówienia do obsługi: 1",
                "Dostawy w drodze: 1",
                "Zlecenia druku z plików klientów do sprawdzenia: 2");
    }

    @Test
    void salesTodayCountsOnlyTodaysOrdersWithKnownDate() {
        // Zamówienia w teście nie były zapisane w bazie, więc nie mają daty utworzenia.
        assertThat(service.build(Role.MANAGER).salesToday()).isEqualByComparingTo("0");
    }

    @Test
    void salesSeesOrdersButNoPrintersMaterialsOrDeliveries() {
        Dashboard dashboard = service.build(Role.SALES);

        assertThat(dashboard.ordersToHandle()).isEqualTo(1);
        assertThat(dashboard.printersTotal()).isNull();
        assertThat(dashboard.lowMaterials()).isNull();
        assertThat(dashboard.alerts()).extracting(Alert::type).containsExactly(Alert.Type.NEW_ORDERS, Alert.Type.PRINT_REQUESTS);
        verifyNoInteractions(printers, materials, purchaseOrders);
    }

    @Test
    void operatorSeesPrintersButNoOrdersOrDeliveries() {
        Dashboard dashboard = service.build(Role.OPERATOR);

        assertThat(dashboard.salesToday()).isNull();
        assertThat(dashboard.ordersToHandle()).isNull();
        assertThat(dashboard.printersTotal()).isEqualTo(3);
        assertThat(dashboard.alerts()).extracting(Alert::type)
                .doesNotContain(Alert.Type.NEW_ORDERS, Alert.Type.DELIVERY_PENDING);
        verify(orders, never()).findActive();
        verify(purchaseOrders, never()).countAwaitingDelivery();
    }
}
