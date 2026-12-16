package pl.warstwa.app.domain;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.math.BigDecimal;
import java.time.ZoneOffset;
import java.util.Arrays;
import java.util.Collections;

import pl.warstwa.app.data.remote.dto.OrderDto;
import pl.warstwa.app.data.session.StaffRole;

public class OrderStatusTest {

    @Test
    public void transitionsMatchServerRules() {
        assertEquals(Arrays.asList(OrderStatus.PAID, OrderStatus.CANCELLED), OrderStatus.NEW.allowedNext());
        assertEquals(Arrays.asList(OrderStatus.IN_PRODUCTION, OrderStatus.SHIPPED, OrderStatus.CANCELLED),
                OrderStatus.PAID.allowedNext());
        assertEquals(Arrays.asList(OrderStatus.SHIPPED, OrderStatus.CANCELLED), OrderStatus.IN_PRODUCTION.allowedNext());
        assertTrue(OrderStatus.SHIPPED.allowedNext().isEmpty());
        assertTrue(OrderStatus.CANCELLED.allowedNext().isEmpty());
    }

    @Test
    public void onlyUnfinishedOrdersAreActive() {
        assertTrue(OrderStatus.NEW.isActive());
        assertTrue(OrderStatus.PAID.isActive());
        assertTrue(OrderStatus.IN_PRODUCTION.isActive());
        assertFalse(OrderStatus.SHIPPED.isActive());
        assertFalse(OrderStatus.CANCELLED.isActive());
    }

    @Test
    public void unknownStatusFromServerIsSafe() {
        assertEquals(OrderStatus.UNKNOWN, OrderStatus.fromName("RETURNED"));
        assertEquals(OrderStatus.UNKNOWN, OrderStatus.fromName(null));
        assertTrue(OrderStatus.UNKNOWN.allowedNext().isEmpty());
        assertEquals("Nowe", OrderStatus.fromName("NEW").label());
    }

    @Test
    public void orderSummarizesItems() {
        OrderDto order = new OrderDto(2, "W-2611-0002", "Klient", "k@example.com", "NEW",
                Arrays.asList(new OrderDto.Item("Brelok z logo", 2, new BigDecimal("15"), "Ania"),
                        new OrderDto.Item("Doniczka", 1, new BigDecimal("39"), null)),
                new BigDecimal("69"), null, null, "EN", "2026-11-04T14:30:00Z",
                Arrays.asList(new OrderDto.StatusChange(null, "NEW", "sklep WWW", "2026-11-04T14:30:00Z"),
                        new OrderDto.StatusChange("NEW", "PAID", "sprzedaz", "2026-11-04T15:00:00Z")));

        assertEquals("2 × Brelok z logo „Ania”, 1 × Doniczka", order.itemsSummary());
        assertTrue(order.inEnglish());
        assertTrue(order.safeItems().get(0).hasPersonalization());
        assertFalse(order.safeItems().get(1).hasPersonalization());
        assertEquals(OrderStatus.NEW, order.orderStatus());
        assertEquals(new BigDecimal("30"), order.safeItems().get(0).lineTotal());
        assertEquals(OrderStatus.PAID, order.safeHistory().get(1).newStatus());
        OrderDto listEntry = new OrderDto(3, "W-3", "K", "k@k.pl", "NEW", null, BigDecimal.ONE, null, null, null, null, null);
        assertEquals("", listEntry.itemsSummary());
        assertFalse(listEntry.inEnglish());
        assertTrue(listEntry.safeHistory().isEmpty());
        assertEquals("", new OrderDto(4, "W-4", "K", "k@k.pl", "NEW", Collections.emptyList(), BigDecimal.ONE, null, null, null, null, null)
                .itemsSummary());
    }

    @Test
    public void datesAreShownInLocalFormat() {
        assertEquals("04.11.2026 14:30", Dates.display("2026-11-04T14:30:00Z", ZoneOffset.UTC));
        assertEquals("—", Dates.display(null, ZoneOffset.UTC));
        assertEquals("—", Dates.display("dzisiaj", ZoneOffset.UTC));
    }

    @Test
    public void everyoneExceptOperatorHandlesOrders() {
        assertTrue(StaffRole.OWNER.canHandleOrders());
        assertTrue(StaffRole.SALES.canHandleOrders());
        assertTrue(StaffRole.WAREHOUSE.canHandleOrders());
        assertFalse(StaffRole.OPERATOR.canHandleOrders());
    }
}
