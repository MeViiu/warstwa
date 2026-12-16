package pl.warstwa.app.domain;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.math.BigDecimal;
import java.util.Arrays;
import java.util.Collections;

import pl.warstwa.app.data.remote.dto.DashboardDto;
import pl.warstwa.app.data.remote.dto.PurchaseOrderDto;
import pl.warstwa.app.data.session.StaffRole;

public class PurchaseStatusTest {

    @Test
    public void transitionsMatchServerRules() {
        assertEquals(Arrays.asList(PurchaseStatus.ORDERED, PurchaseStatus.CANCELLED), PurchaseStatus.DRAFT.allowedNext());
        assertEquals(Arrays.asList(PurchaseStatus.RECEIVED, PurchaseStatus.CANCELLED), PurchaseStatus.ORDERED.allowedNext());
        assertTrue(PurchaseStatus.RECEIVED.allowedNext().isEmpty());
        assertTrue(PurchaseStatus.CANCELLED.allowedNext().isEmpty());
        assertTrue(PurchaseStatus.UNKNOWN.allowedNext().isEmpty());
    }

    @Test
    public void actionsHaveButtonLabels() {
        assertEquals("Wyślij do dostawcy", PurchaseStatus.ORDERED.actionLabel());
        assertEquals("Przyjmij dostawę", PurchaseStatus.RECEIVED.actionLabel());
        assertEquals("Anuluj zamówienie", PurchaseStatus.CANCELLED.actionLabel());
        assertEquals(PurchaseStatus.UNKNOWN, PurchaseStatus.fromName("LOST"));
        assertEquals("Szkic", PurchaseStatus.fromName("DRAFT").label());
    }

    @Test
    public void orderSummarizesLinesWithUnits() {
        PurchaseOrderDto order = new PurchaseOrderDto(1, "Z-2611-0001", "Hurtownia", "DRAFT",
                Arrays.asList(new PurchaseOrderDto.Line("PLA złoty", new BigDecimal("552"), "g", null, new BigDecimal("48")),
                        new PurchaseOrderDto.Line("Kółko 25 mm", new BigDecimal("63"), "szt.", null, new BigDecimal("37"))),
                null, null, null);

        assertEquals("552 g PLA złoty, 63 szt. Kółko 25 mm", order.linesSummary());
        assertFalse(order.hasKnownValue());
        assertTrue(new PurchaseOrderDto(3, "Z-3", "H", "DRAFT", Collections.singletonList(
                new PurchaseOrderDto.Line("PLA", new BigDecimal("1000"), "g", new BigDecimal("0.09"), BigDecimal.ZERO)),
                new BigDecimal("90"), null, null).hasKnownValue());
        assertEquals(PurchaseStatus.DRAFT, order.purchaseStatus());
        assertTrue(new PurchaseOrderDto(2, "Z-2", "H", "DRAFT", null, null, null, null).safeLines().isEmpty());
    }

    @Test
    public void dashboardWithoutAlertsIsSafe() {
        assertTrue(new DashboardDto(null, null, null, null, null, null).safeAlerts().isEmpty());
        assertEquals(1, new DashboardDto(BigDecimal.ZERO, 1L, 1, 2, 0L,
                Collections.singletonList(new DashboardDto.Alert("INFO", "NEW_ORDERS", "Nowe zamówienia: 1")))
                .safeAlerts().size());
    }

    @Test
    public void purchasingIsForManagementAndWarehouse() {
        assertTrue(StaffRole.OWNER.canPurchase());
        assertTrue(StaffRole.MANAGER.canPurchase());
        assertTrue(StaffRole.WAREHOUSE.canPurchase());
        assertFalse(StaffRole.OPERATOR.canPurchase());
        assertFalse(StaffRole.SALES.canPurchase());
    }
}
