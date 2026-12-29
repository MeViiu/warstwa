package pl.warstwa.app.data.remote;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import com.google.gson.Gson;
import com.google.gson.JsonObject;

import org.junit.Test;

import java.io.InputStreamReader;
import java.io.Reader;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.Objects;

import pl.warstwa.app.data.remote.dto.DashboardDto;
import pl.warstwa.app.data.remote.dto.OrderDto;
import pl.warstwa.app.data.remote.dto.PrintRequestDto;
import pl.warstwa.app.data.remote.dto.RefundDto;
import pl.warstwa.app.data.remote.dto.StockAdjustmentRequest;
import pl.warstwa.app.data.remote.dto.SupplierDto;
import pl.warstwa.app.data.remote.dto.SupplierRequest;
import pl.warstwa.app.domain.OrderStatus;

/**
 * Zgodność z serwerem: próbki w {@code resources/server} to prawdziwe odpowiedzi API,
 * więc zmiana nazwy pola po którejś stronie wychodzi w testach, a nie na ekranie.
 */
public class ServerContractTest {

    private final Gson gson = new Gson();

    private <T> T sample(String name, Class<T> type) throws Exception {
        try (Reader reader = new InputStreamReader(Objects.requireNonNull(
                getClass().getResourceAsStream("/server/" + name + ".json")), StandardCharsets.UTF_8)) {
            return gson.fromJson(reader, type);
        }
    }

    @Test
    public void printRequestShowsOptionsDeliveryAndChosenPlate() throws Exception {
        PrintRequestDto request = sample("printRequest", PrintRequestDto.class);

        assertEquals("PLA · 2 szt. · 30% · Dokładna 0,12 mm · skala 150% · płyta 2 · czarny",
                request.optionsSummary());
        assertEquals("Paczkomat WAW01M", request.deliveryLabel());
        assertEquals("Płyta 2: Mala (z 2 w projekcie)", request.plateLabel());
        assertEquals(12, request.triangleCount());
        assertEquals(1, request.platesToPrint().size());
        assertEquals(1, request.platesToPrint().get(0).objects());
    }

    @Test
    public void paidOrderCanBeRefundedAndShowsItsHistory() throws Exception {
        OrderDto order = sample("order", OrderDto.class);

        assertTrue(order.canRefund());
        assertEquals(0, new BigDecimal("12").compareTo(order.refundable()));
        assertEquals(OrderStatus.PAID, order.safeHistory().get(1).newStatus());
        assertEquals("NEW", order.safeHistory().get(1).oldStatus());
        assertTrue(order.inEnglish());
    }

    @Test
    public void onlineRefundIsRecognised() throws Exception {
        assertTrue(sample("refunds", RefundDto[].class)[0].online());
    }

    @Test
    public void supplierNoteAndAlertTypeAreRead() throws Exception {
        assertEquals("Dostawa 2 dni", sample("supplier", SupplierDto.class).notes());
        assertEquals("NEW_ORDERS", sample("alert", DashboardDto.class).safeAlerts().get(0).code());
    }

    @Test
    public void requestsUseFieldNamesExpectedByServer() {
        JsonObject restock = gson.toJsonTree(new StockAdjustmentRequest(BigDecimal.TEN, null)).getAsJsonObject();
        JsonObject supplier = gson.toJsonTree(new SupplierRequest("H", null, null, "uwaga")).getAsJsonObject();

        assertEquals(BigDecimal.TEN, restock.get("amount").getAsBigDecimal());
        assertEquals("uwaga", supplier.get("note").getAsString());
    }
}
