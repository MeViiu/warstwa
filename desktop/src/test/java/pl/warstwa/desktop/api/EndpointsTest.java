package pl.warstwa.desktop.api;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.http.converter.json.JacksonJsonHttpMessageConverter;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;
import pl.warstwa.desktop.api.dto.ManagementDtos.DiscountRequest;
import pl.warstwa.desktop.api.dto.ManagementDtos.EmployeeRequest;
import pl.warstwa.desktop.api.dto.ManagementDtos.Pricing;
import pl.warstwa.desktop.api.dto.ManagementDtos.SupplierRequest;
import pl.warstwa.desktop.api.dto.StaffDtos.RefundRequest;
import tools.jackson.databind.json.JsonMapper;

import java.math.BigDecimal;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

/** Każdy adres używany przez ekrany: właściwa metoda, ścieżka i treść, a odpowiedź wraca do ekranu. */
class EndpointsTest {

    private static final String API = "http://serwer:8080";

    private MockRestServiceServer server;
    private WarstwaClient client;
    private ManagementClient management;

    @BeforeEach
    void setUp() {
        JsonMapper json = ApiJson.mapper();
        RestClient.Builder builder = RestClient.builder()
                .configureMessageConverters(converters -> converters.registerDefaults()
                        .withJsonConverter(new JacksonJsonHttpMessageConverter(json)));
        server = MockRestServiceServer.bindTo(builder).build();
        ApiTransport transport = new ApiTransport(builder, new ApiProperties(API, null), () -> Optional.of("t"), json);
        client = new WarstwaClient(transport);
        management = new ManagementClient(transport);
    }

    private void expectGet(String path, String json) {
        server.expect(requestTo(API + path)).andExpect(method(HttpMethod.GET))
                .andRespond(withSuccess(json, MediaType.APPLICATION_JSON));
    }

    private void expect(HttpMethod verb, String path, String body, String json) {
        var expectation = server.expect(requestTo(API + path)).andExpect(method(verb));
        if (body != null) {
            expectation.andExpect(content().json(body));
        }
        expectation.andRespond(withSuccess(json, MediaType.APPLICATION_JSON));
    }

    @Test
    void ordersPrintRequestsAndRefunds() {
        expectGet("/api/v1/dashboard", "{\"salesToday\":12.5,\"alerts\":[]}");
        expectGet("/api/v1/print-requests", "[{\"id\":3,\"number\":\"D-3\"}]");
        expectGet("/api/v1/orders", "[{\"id\":9,\"number\":\"W-9\"}]");
        expectGet("/api/v1/orders/9", "{\"id\":9,\"number\":\"W-9\",\"language\":\"EN\"}");
        expectGet("/api/v1/orders/9/refunds", "[{\"id\":1,\"amount\":5,\"method\":\"ONLINE\"}]");
        expect(HttpMethod.POST, "/api/v1/orders/9/refunds", "{\"amount\":5,\"reason\":\"Brak koloru\",\"cancel\":true}",
                "{\"id\":2,\"amount\":5}");
        expectGet("/api/v1/print-requests/3/refunds", "[]");
        expect(HttpMethod.POST, "/api/v1/print-requests/3/refunds", "{\"amount\":7,\"reason\":\"x\",\"cancel\":false}",
                "{\"id\":4,\"amount\":7}");
        server.expect(requestTo(API + "/api/v1/print-requests/3/plates/2/thumbnail"))
                .andRespond(withSuccess(new byte[]{(byte) 0x89, 'P', 'N', 'G'}, MediaType.IMAGE_PNG));
        expectGet("/api/v1/products", "[{\"id\":5,\"sku\":\"BRL\"}]");
        expectGet("/api/v1/materials", "[{\"id\":6,\"kind\":\"FILAMENT\"}]");

        assertThat(client.dashboard().salesToday()).isEqualByComparingTo("12.5");
        assertThat(client.printRequests()).extracting(r -> r.number()).containsExactly("D-3");
        assertThat(client.orders()).extracting(o -> o.number()).containsExactly("W-9");
        assertThat(client.order(9).inEnglish()).isTrue();
        assertThat(client.orderRefunds(9)).singleElement().matches(r -> r.online());
        assertThat(client.refundOrder(9, new RefundRequest(new BigDecimal("5"), "Brak koloru", true)).id()).isEqualTo(2);
        assertThat(client.printRefunds(3)).isEmpty();
        assertThat(client.refundPrint(3, new RefundRequest(new BigDecimal("7"), "x", false)).id()).isEqualTo(4);
        assertThat(client.plateThumbnail(3, 2)).startsWith((byte) 0x89);
        assertThat(client.products()).extracting(p -> p.sku()).containsExactly("BRL");
        assertThat(client.materials()).singleElement().matches(m -> m.filament());
        server.verify();
    }

    @Test
    void inventoryTrashTeamAndSettings() {
        expectGet("/api/v1/products/5", "{\"id\":5,\"name\":\"Brelok\"}");
        expect(HttpMethod.POST, "/api/v1/materials/6/restock", "{\"amount\":250}", "{\"id\":6,\"quantity\":350}");
        expectGet("/api/v1/products/trash", "[{\"id\":7}]");
        expectGet("/api/v1/materials/trash", "[{\"id\":8}]");
        expectGet("/api/v1/discount-codes/trash", "[{\"id\":9,\"code\":\"STARY\"}]");
        expectGet("/api/v1/employees", "[{\"id\":1,\"username\":\"anna\"}]");
        expect(HttpMethod.POST, "/api/v1/employees", "{\"username\":\"jan\",\"role\":\"SALES\",\"password\":\"dlugiehaslo12\"}",
                "{\"id\":2,\"username\":\"jan\"}");
        expect(HttpMethod.PUT, "/api/v1/employees/2", "{\"username\":\"jan\",\"active\":false}", "{\"id\":2,\"active\":false}");
        expectGet("/api/v1/emails", "[{\"id\":1,\"status\":\"SENT\"}]");
        expectGet("/api/v1/discount-codes", "[{\"id\":3,\"code\":\"WIOSNA\"}]");
        expect(HttpMethod.POST, "/api/v1/discount-codes", "{\"code\":\"LATO\",\"type\":\"PERCENT\"}", "{\"id\":4,\"code\":\"LATO\"}");
        expect(HttpMethod.PUT, "/api/v1/discount-codes/4", "{\"code\":\"LATO\"}", "{\"id\":4,\"code\":\"LATO\"}");
        expectGet("/api/v1/pricing", "{\"pricePerKg\":{\"PLA\":90},\"printerCount\":3}");
        expect(HttpMethod.PUT, "/api/v1/pricing", "{\"pricePerKg\":{\"PLA\":95},\"printerCount\":3}",
                "{\"pricePerKg\":{\"PLA\":95},\"printerCount\":3}");

        assertThat(management.product(5).name()).isEqualTo("Brelok");
        assertThat(management.restockMaterial(6, new pl.warstwa.desktop.api.dto.ManagementDtos.AmountRequest(
                new BigDecimal("250"))).quantity()).isEqualByComparingTo("350");
        assertThat(management.productsTrash()).hasSize(1);
        assertThat(management.materialsTrash()).hasSize(1);
        assertThat(management.discountsTrash()).extracting(d -> d.code()).containsExactly("STARY");
        assertThat(management.employees()).extracting(e -> e.username()).containsExactly("anna");
        assertThat(management.saveEmployee(null, new EmployeeRequest("jan", "Jan", "SALES", true, "dlugiehaslo12")).id())
                .isEqualTo(2);
        assertThat(management.saveEmployee(2L, new EmployeeRequest("jan", "Jan", "SALES", false, null)).active()).isFalse();
        assertThat(management.emails()).extracting(e -> e.status()).containsExactly("SENT");
        assertThat(management.discounts()).extracting(d -> d.code()).containsExactly("WIOSNA");
        DiscountRequest lato = new DiscountRequest("LATO", null, "PERCENT", BigDecimal.TEN, "ALL", null, null, null, null, true);
        assertThat(management.saveDiscount(null, lato).id()).isEqualTo(4);
        assertThat(management.saveDiscount(4L, lato).id()).isEqualTo(4);
        Pricing pricing = management.pricing();
        assertThat(pricing.printerCount()).isEqualTo(3);
        Pricing changed = new Pricing(Map.of("PLA", new BigDecimal("95")), null, 0, null, null, 0, null, null, null,
                null, 0, 0, 0, null, null, 3);
        assertThat(management.savePricing(changed).pricePerKg()).containsEntry("PLA", new BigDecimal("95"));
        server.verify();
    }

    @Test
    void purchasingAndProduction() {
        expectGet("/api/v1/purchase-orders/suggestions", "[{\"materialId\":1,\"materialName\":\"PLA złoty\"}]");
        expectGet("/api/v1/purchase-orders", "[{\"id\":1,\"number\":\"Z-1\",\"status\":\"DRAFT\"}]");
        expectGet("/api/v1/suppliers", "[{\"id\":2,\"name\":\"Filamenty\"}]");
        expect(HttpMethod.POST, "/api/v1/suppliers", "{\"name\":\"Nowy\",\"email\":\"n@example.com\"}",
                "{\"id\":3,\"name\":\"Nowy\"}");
        expectGet("/api/v1/recipes", "[{\"id\":4,\"productName\":\"Brelok\",\"maxUnits\":35}]");

        assertThat(management.purchaseSuggestions()).extracting(s -> s.materialName()).containsExactly("PLA złoty");
        assertThat(management.purchaseOrders()).extracting(o -> o.number()).containsExactly("Z-1");
        assertThat(management.suppliers()).extracting(s -> s.name()).containsExactly("Filamenty");
        assertThat(management.createSupplier(new SupplierRequest("Nowy", "n@example.com", null, null)).id()).isEqualTo(3);
        assertThat(management.recipes()).singleElement().matches(r -> r.maxUnits() == 35);
        server.verify();
    }

    @Test
    void uploadedPhotoKeepsItsFileName() {
        server.expect(requestTo(API + "/api/v1/products/5/images"))
                .andExpect(content().string(org.hamcrest.Matchers.containsString("filename=\"brelok.png\"")))
                .andRespond(withSuccess("[1]", MediaType.APPLICATION_JSON));

        assertThat(management.addProductImage(5, "brelok.png", new byte[]{1, 2})).containsExactly(1L);
        server.verify();
    }
}
