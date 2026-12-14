package pl.warstwa.api.web;

import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.Test;
import pl.warstwa.api.IntegrationTestBase;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static pl.warstwa.api.domain.employee.Role.MANAGER;
import static pl.warstwa.api.domain.employee.Role.OPERATOR;
import static pl.warstwa.api.domain.employee.Role.OWNER;
import static pl.warstwa.api.domain.employee.Role.SALES;

/** Raport z prawdziwych danych: wpłata online, wpłata ręczna, zwrot i eksport CSV. */
class SalesReportIntegrationTest extends IntegrationTestBase {

    private static final String SHOP_KEY = "testowy-klucz-sklepu";

    private long order(String customer, int quantity) throws Exception {
        String number = json(mvc.perform(withJson(post("/api/v1/public/orders"), Map.of("customerName", customer,
                "customerEmail", "klient@example.com", "lines", List.of(Map.of("sku", "RAP-1", "quantity", quantity))))
                .header("X-Shop-Key", SHOP_KEY))).get("number").asText();
        for (JsonNode order : json(getAs(OWNER, "/api/v1/orders"))) {
            if (order.get("number").asText().equals(number)) {
                return order.get("id").asLong();
            }
        }
        throw new AssertionError("Brak zamówienia");
    }

    @Test
    void reportCountsPaymentsMinusRefundsAndExportsCsv() throws Exception {
        postAs(OWNER, "/api/v1/products", Map.of("sku", "RAP-1", "name", "Doniczka", "price", 20, "quantity", 20,
                "minQuantity", 1));
        long online = order("Anna", 3);
        String number = json(getAs(OWNER, "/api/v1/orders/" + online)).get("number").asText();
        String publicId = json(mvc.perform(post("/api/v1/public/orders/" + number + "/payment")
                .header("X-Shop-Key", SHOP_KEY))).get("publicId").asText();
        mvc.perform(withJson(post("/api/v1/public/payments/" + publicId + "/sandbox"), Map.of("paid", true))
                .header("X-Shop-Key", SHOP_KEY));
        long manual = order("=HYPERLINK(\"zly\")", 1);
        patchAs(SALES, "/api/v1/orders/" + manual + "/status", Map.of("status", "PAID"));
        order("Nieopłacone", 2);
        postAs(MANAGER, "/api/v1/orders/" + online + "/refunds", Map.of("amount", 15, "reason", "Pęknięta; jedna sztuka"))
                .andExpect(status().isCreated());
        String today = LocalDate.now(ZoneId.of("Europe/Warsaw")).toString();

        getAs(MANAGER, "/api/v1/reports/sales")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.days.length()").value(30))
                .andExpect(jsonPath("$.to").value(today))
                .andExpect(jsonPath("$.totals.gross").value(80.0))
                .andExpect(jsonPath("$.totals.refunds").value(15.0))
                .andExpect(jsonPath("$.totals.net").value(65.0))
                .andExpect(jsonPath("$.totals.shopCount").value(2))
                .andExpect(jsonPath("$.totals.average").value(40.0))
                .andExpect(jsonPath("$.days[29].shop").value(80.0))
                .andExpect(jsonPath("$.topProducts[0].name").value("Doniczka"))
                .andExpect(jsonPath("$.topProducts[0].quantity").value(4))
                .andExpect(jsonPath("$.methods[0].online").value(true))
                .andExpect(jsonPath("$.methods[0].paid").value(60.0))
                .andExpect(jsonPath("$.methods[1].paid").value(20.0));

        byte[] csv = getAs(OWNER, "/api/v1/reports/sales/csv?from=" + today + "&to=" + today)
                .andExpect(header().string("Content-Disposition", org.hamcrest.Matchers.containsString(
                        "sprzedaz-" + today + "-" + today + ".csv")))
                .andReturn().getResponse().getContentAsByteArray();
        String text = new String(csv, StandardCharsets.UTF_8);
        assertThat(text).startsWith("﻿Data;Rodzaj;Numer");
        assertThat(text).contains(";Zamówienie;" + number + ";Anna;60,00;;;online;");
        assertThat(text).contains("'=HYPERLINK(\"\"zly\"\")");
        assertThat(text).contains(";Zwrot;" + number + ";;-15,00;;;online;\"Pęknięta; jedna sztuka\"");
        assertThat(text).doesNotContain("Nieopłacone");
    }

    @Test
    void reportIsForManagersAndChecksPeriod() throws Exception {
        getAs(OPERATOR, "/api/v1/reports/sales").andExpect(status().isForbidden());
        getAs(SALES, "/api/v1/reports/sales/csv").andExpect(status().isForbidden());
        getAs(OWNER, "/api/v1/reports/sales?from=2026-05-01&to=2026-04-01").andExpect(status().isConflict());
        getAs(OWNER, "/api/v1/reports/sales?from=2024-01-01&to=2026-01-01").andExpect(status().isConflict());
        getAs(OWNER, "/api/v1/reports/sales?from=2026-02-01&to=2026-02-28")
                .andExpect(jsonPath("$.days.length()").value(28))
                .andExpect(jsonPath("$.totals.gross").value(0));
    }
}
