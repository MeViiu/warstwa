package pl.warstwa.api.application.dashboard;

import org.springframework.stereotype.Service;
import pl.warstwa.api.application.inventory.MaterialService;
import pl.warstwa.api.application.order.OrderService;
import pl.warstwa.api.application.printer.PrinterService;
import pl.warstwa.api.application.printer.PrinterStatus;
import pl.warstwa.api.application.purchase.PurchaseOrderService;
import pl.warstwa.api.application.quote.PrintRequestService;
import pl.warstwa.api.domain.employee.Role;
import pl.warstwa.api.domain.inventory.ProductionMaterial;
import pl.warstwa.api.domain.order.CustomerOrder;
import pl.warstwa.api.domain.order.OrderStatus;
import pl.warstwa.api.domain.printer.AmsSlot;
import pl.warstwa.api.domain.printer.PrinterState;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

/** Zbiera liczby i alerty na pulpit, pokazując każdej roli tylko to, do czego ma dostęp. */
@Service
public class DashboardService {

    static final int LOW_AMS_PERCENT = 20;
    private static final ZoneId SHOP_ZONE = ZoneId.of("Europe/Warsaw");
    private static final Set<OrderStatus> TO_HANDLE = EnumSet.of(OrderStatus.NEW, OrderStatus.PAID, OrderStatus.IN_PRODUCTION);
    private static final Set<Role> PRINT_REQUESTS = EnumSet.of(Role.OWNER, Role.MANAGER, Role.OPERATOR, Role.SALES);
    private static final Set<Role> PURCHASING = EnumSet.of(Role.OWNER, Role.MANAGER, Role.WAREHOUSE);

    private final OrderService orders;
    private final MaterialService materials;
    private final PrinterService printers;
    private final PurchaseOrderService purchaseOrders;
    private final PrintRequestService printRequests;
    private final Clock clock;

    public DashboardService(OrderService orders, MaterialService materials, PrinterService printers,
                            PurchaseOrderService purchaseOrders, PrintRequestService printRequests, Clock clock) {
        this.orders = orders;
        this.materials = materials;
        this.printers = printers;
        this.purchaseOrders = purchaseOrders;
        this.printRequests = printRequests;
        this.clock = clock;
    }

    public Dashboard build(Role role) {
        List<Alert> alerts = new ArrayList<>();
        BigDecimal salesToday = null;
        Long ordersToHandle = null;
        Integer printersRunning = null;
        Integer printersTotal = null;
        Long lowMaterials = null;

        if (role != Role.OPERATOR) {
            List<CustomerOrder> activeOrders = orders.findActive();
            salesToday = salesToday(activeOrders);
            ordersToHandle = activeOrders.stream().filter(order -> TO_HANDLE.contains(order.getStatus())).count();
            long newOrders = activeOrders.stream().filter(order -> order.getStatus() == OrderStatus.NEW).count();
            if (newOrders > 0) {
                alerts.add(new Alert(Alert.Severity.INFO, Alert.Type.NEW_ORDERS, "Nowe zamówienia do obsługi: " + newOrders));
            }
        }
        if (role != Role.SALES) {
            List<PrinterStatus> statuses = printers.statusOfAll();
            printersTotal = statuses.size();
            printersRunning = (int) statuses.stream().filter(status -> status.snapshot().state() == PrinterState.RUNNING).count();
            statuses.forEach(status -> addPrinterAlerts(status, alerts));
            List<ProductionMaterial> low = materials.findLowStock();
            lowMaterials = (long) low.size();
            low.forEach(material -> alerts.add(new Alert(Alert.Severity.WARNING, Alert.Type.MATERIAL_LOW,
                    "Mało: %s (%s %s, próg %s %s)".formatted(material.getName(),
                            plain(material.getQuantity()), material.unit().symbol(),
                            plain(material.getMinQuantity()), material.unit().symbol()))));
        }
        if (PURCHASING.contains(role)) {
            long awaiting = purchaseOrders.countAwaitingDelivery();
            if (awaiting > 0) {
                alerts.add(new Alert(Alert.Severity.INFO, Alert.Type.DELIVERY_PENDING, "Dostawy w drodze: " + awaiting));
            }
        }
        if (PRINT_REQUESTS.contains(role)) {
            long toReview = printRequests.countAwaitingReview();
            if (toReview > 0) {
                alerts.add(new Alert(Alert.Severity.INFO, Alert.Type.PRINT_REQUESTS,
                        "Zlecenia druku z plików klientów do sprawdzenia: " + toReview));
            }
        }
        alerts.sort(Comparator.comparing(Alert::severity));
        return new Dashboard(salesToday, ordersToHandle, printersRunning, printersTotal, lowMaterials, alerts);
    }

    private BigDecimal salesToday(List<CustomerOrder> activeOrders) {
        LocalDate today = LocalDate.now(clock.withZone(SHOP_ZONE));
        return activeOrders.stream()
                .filter(order -> order.getStatus() != OrderStatus.CANCELLED)
                .filter(order -> order.getCreatedAt() != null
                        && order.getCreatedAt().atZone(SHOP_ZONE).toLocalDate().equals(today))
                .map(CustomerOrder::total)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private static void addPrinterAlerts(PrinterStatus status, List<Alert> alerts) {
        String printer = status.printer().getName();
        PrinterState state = status.snapshot().state();
        if (state == PrinterState.FAILED) {
            alerts.add(new Alert(Alert.Severity.CRITICAL, Alert.Type.PRINTER_ERROR, "Drukarka " + printer + ": błąd wydruku"));
        } else if (state == PrinterState.OFFLINE) {
            alerts.add(new Alert(Alert.Severity.WARNING, Alert.Type.PRINTER_OFFLINE, "Drukarka " + printer + " nie odpowiada"));
        }
        for (AmsSlot slot : status.snapshot().amsSlots()) {
            if (slot.isLow(LOW_AMS_PERCENT)) {
                alerts.add(new Alert(Alert.Severity.WARNING, Alert.Type.AMS_LOW, "Drukarka %s, AMS slot %d: %s, zostało %d%%"
                        .formatted(printer, slot.trayIndex() + 1, slot.material(), slot.remainPercent())));
            }
        }
    }

    private static String plain(BigDecimal value) {
        return value.stripTrailingZeros().toPlainString();
    }
}
