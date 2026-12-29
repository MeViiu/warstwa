package pl.warstwa.desktop.api;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.http.converter.json.JacksonJsonHttpMessageConverter;
import org.springframework.web.client.RestClient;
import tools.jackson.databind.json.JsonMapper;
import pl.warstwa.desktop.api.dto.ManagementDtos.AmountRequest;
import pl.warstwa.desktop.api.dto.ManagementDtos.EmployeeRequest;
import pl.warstwa.desktop.api.dto.ManagementDtos.MaterialRequest;
import pl.warstwa.desktop.api.dto.ManagementDtos.ProductRequest;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withNoContent;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class ManagementClientTest {

    private static final String API = "http://serwer:8080";

    private MockRestServiceServer server;
    private ManagementClient client;

    @BeforeEach
    void setUp() {
        JsonMapper json = ApiJson.mapper();
        RestClient.Builder builder = RestClient.builder()
                .configureMessageConverters(converters -> converters.registerDefaults().withJsonConverter(new JacksonJsonHttpMessageConverter(json)));
        server = MockRestServiceServer.bindTo(builder).build();
        client = new ManagementClient(new ApiTransport(builder, new ApiProperties(API, null), () -> Optional.of("t"), json));
    }

    private static ProductRequest product() {
        return new ProductRequest("BRL-1", "Brelok", null, new BigDecimal("12.00"), BigDecimal.ONE, BigDecimal.ZERO,
                null, "KEYRINGS", null, null, "PLA", null, false, 3, null, null, 0, false, BigDecimal.ZERO);
    }

    @Test
    void newProductIsPostedAndExistingOneIsPut() {
        server.expect(requestTo(API + "/api/v1/products")).andExpect(method(HttpMethod.POST))
                .andExpect(header("Authorization", "Bearer t"))
                .andExpect(content().json("{\"sku\":\"BRL-1\",\"category\":\"KEYRINGS\",\"personalizationMaxLength\":0}"))
                .andRespond(withSuccess("{\"id\":5,\"name\":\"Brelok\"}", MediaType.APPLICATION_JSON));
        server.expect(requestTo(API + "/api/v1/products/5")).andExpect(method(HttpMethod.PUT))
                .andRespond(withSuccess("{\"id\":5,\"name\":\"Brelok\"}", MediaType.APPLICATION_JSON));
        server.expect(requestTo(API + "/api/v1/products/5/restock")).andExpect(method(HttpMethod.POST))
                .andExpect(content().json("{\"amount\":10}"))
                .andRespond(withSuccess("{\"id\":5,\"quantity\":11}", MediaType.APPLICATION_JSON));

        assertThat(client.saveProduct(null, product()).id()).isEqualTo(5);
        assertThat(client.saveProduct(5L, product()).id()).isEqualTo(5);
        assertThat(client.restockProduct(5, new AmountRequest(BigDecimal.TEN)).quantity()).isEqualByComparingTo("11");
        server.verify();
    }

    @Test
    void materialCarriesItsKindForTheServer() {
        server.expect(requestTo(API + "/api/v1/materials")).andExpect(method(HttpMethod.POST))
                .andExpect(content().json("{\"kind\":\"FILAMENT\",\"material\":\"PETG\",\"colorHex\":\"#112233\"}"))
                .andRespond(withSuccess("{\"id\":3,\"kind\":\"FILAMENT\",\"name\":\"PETG czarny\"}", MediaType.APPLICATION_JSON));

        assertThat(client.saveMaterial(null, new MaterialRequest("FILAMENT", "PETG czarny", "PETG", "#112233", null,
                BigDecimal.ZERO, BigDecimal.TEN, null, null)).filament()).isTrue();
    }

    @Test
    void photosAreUploadedAsMultipartAndOrderComesBack() {
        server.expect(requestTo(API + "/api/v1/products/5/images")).andExpect(method(HttpMethod.POST))
                .andExpect(header("Content-Type", org.hamcrest.Matchers.startsWith("multipart/form-data")))
                .andRespond(withSuccess("[7,8]", MediaType.APPLICATION_JSON));
        server.expect(requestTo(API + "/api/v1/products/5/images/8/main")).andExpect(method(HttpMethod.POST))
                .andRespond(withSuccess("[8,7]", MediaType.APPLICATION_JSON));
        server.expect(requestTo(API + "/api/v1/products/5/images/7")).andExpect(method(HttpMethod.DELETE))
                .andRespond(withSuccess("[8]", MediaType.APPLICATION_JSON));
        server.expect(requestTo(API + "/api/v1/public/images/8?size=thumb"))
                .andRespond(withSuccess(new byte[]{1, 2}, MediaType.IMAGE_JPEG));

        assertThat(client.addProductImage(5, "foto.jpg", new byte[]{1})).containsExactly(7L, 8L);
        assertThat(client.makeMainProductImage(5, 8)).containsExactly(8L, 7L);
        assertThat(client.removeProductImage(5, 7)).containsExactly(8L);
        assertThat(client.thumbnail(8)).containsExactly(1, 2);
        server.verify();
    }

    @Test
    void trashOnlyForKnownAreas() {
        server.expect(requestTo(API + "/api/v1/materials/3")).andExpect(method(HttpMethod.DELETE)).andRespond(withNoContent());
        server.expect(requestTo(API + "/api/v1/discount-codes/4/restore")).andExpect(method(HttpMethod.POST))
                .andRespond(withSuccess("{}", MediaType.APPLICATION_JSON));
        server.expect(requestTo(API + "/api/v1/products/5/permanent")).andExpect(method(HttpMethod.DELETE))
                .andRespond(withNoContent());

        client.trash("materials", 3);
        client.restore("discount-codes", 4);
        client.deleteForever("products", 5);
        server.verify();
        assertThatThrownBy(() -> client.trash("employees", 1)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> client.deleteForever("../orders", 1)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void validationErrorsListTheFieldsInPolish() {
        server.expect(requestTo(API + "/api/v1/employees")).andRespond(withStatus(HttpStatus.BAD_REQUEST)
                .contentType(MediaType.APPLICATION_PROBLEM_JSON)
                .body("{\"detail\":\"Popraw zaznaczone pola\",\"errors\":{\"username\":\"nie może być puste\","
                        + "\"password\":\"za krótkie\"}}"));

        assertThatThrownBy(() -> client.saveEmployee(null, new EmployeeRequest("", "X", "SALES", true, "a")))
                .hasMessage("Popraw zaznaczone pola – login: nie może być puste; hasło: za krótkie");
    }

    @Test
    void reportsAskForTheChosenPeriod() {
        server.expect(requestTo(API + "/api/v1/reports/sales?from=2026-10-01&to=2026-10-31"))
                .andRespond(withSuccess("{\"from\":\"2026-10-01\",\"to\":\"2026-10-31\",\"totals\":{\"net\":100.5},"
                        + "\"days\":[{\"date\":\"2026-10-01\",\"shop\":10,\"print\":5}]}", MediaType.APPLICATION_JSON));
        server.expect(requestTo(API + "/api/v1/reports/sales/csv?from=2026-10-01&to=2026-10-31"))
                .andRespond(withSuccess("data;kwota\n", MediaType.parseMediaType("text/csv")));

        var report = client.salesReport(LocalDate.parse("2026-10-01"), LocalDate.parse("2026-10-31"));
        assertThat(report.totals().net()).isEqualByComparingTo("100.5");
        assertThat(report.safeDays().get(0).income()).isEqualByComparingTo("15");
        assertThat(new String(client.salesReportCsv(LocalDate.parse("2026-10-01"), LocalDate.parse("2026-10-31"))))
                .startsWith("data;kwota");
    }

    @Test
    void shortagesProductionAndPrinters() {
        server.expect(requestTo(API + "/api/v1/purchase-orders/from-suggestions")).andExpect(method(HttpMethod.POST))
                .andExpect(content().json("{\"supplierId\":2}"))
                .andRespond(withSuccess("{\"id\":1,\"number\":\"Z-1\",\"status\":\"DRAFT\"}", MediaType.APPLICATION_JSON));
        server.expect(requestTo(API + "/api/v1/purchase-orders/1/status")).andExpect(method(HttpMethod.PATCH))
                .andExpect(content().json("{\"status\":\"RECEIVED\"}"))
                .andRespond(withSuccess("{\"id\":1,\"status\":\"RECEIVED\"}", MediaType.APPLICATION_JSON));
        server.expect(requestTo(API + "/api/v1/recipes/4/produce")).andExpect(content().json("{\"units\":3}"))
                .andRespond(withSuccess("{\"id\":9,\"units\":3}", MediaType.APPLICATION_JSON));
        server.expect(requestTo(API + "/api/v1/printers/status"))
                .andRespond(withSuccess("[{\"printer\":{\"id\":1,\"name\":\"X1C\"},\"state\":\"RUNNING\",\"ams\":null}]",
                        MediaType.APPLICATION_JSON));

        assertThat(client.orderShortages(2).number()).isEqualTo("Z-1");
        assertThat(client.changePurchaseStatus(1, "RECEIVED").status()).isEqualTo("RECEIVED");
        assertThat(client.produce(4, 3).units()).isEqualTo(3);
        assertThat(client.printers().get(0).safeAms()).isEmpty();
        server.verify();
    }
}
