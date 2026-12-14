package pl.warstwa.api.web;

import com.fasterxml.jackson.databind.JsonNode;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import pl.warstwa.api.IntegrationTestBase;
import pl.warstwa.api.domain.quote.TestModels;

import java.util.HashMap;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static pl.warstwa.api.domain.employee.Role.MANAGER;
import static pl.warstwa.api.domain.employee.Role.OPERATOR;
import static pl.warstwa.api.domain.employee.Role.WAREHOUSE;

/** Druk z pliku klienta: wycena w sklepie, zamówienie, śledzenie i obsługa w pracowni. */
class PrintRequestIntegrationTest extends IntegrationTestBase {

    private static final String SHOP_KEY = "testowy-klucz-sklepu";

    private ResultActions upload(String key, byte[] model, String material) throws Exception {
        MockMultipartFile file = new MockMultipartFile("file", "kostka.stl", MediaType.APPLICATION_OCTET_STREAM_VALUE, model);
        var request = multipart("/api/v1/public/quotes").file(file).param("material", material).param("infill", "20")
                .param("quantity", "2");
        return mvc.perform(key == null ? request : request.header("X-Shop-Key", key));
    }

    private static MockHttpServletRequestBuilder asShop(MockHttpServletRequestBuilder request, String token) {
        return request.header("X-Shop-Key", SHOP_KEY).header("X-Quote-Token", token);
    }

    private static Map<String, Object> lockerCustomer() {
        Map<String, Object> customer = new HashMap<>();
        customer.put("name", "Anna Nowak");
        customer.put("email", "anna@example.com");
        customer.put("shippingMethod", "PARCEL_LOCKER");
        customer.put("lockerCode", "waw01m");
        return customer;
    }

    @Test
    void customerGetsQuoteWithoutSeeingCostsAndOrdersIt() throws Exception {
        JsonNode quote = json(upload(SHOP_KEY, TestModels.binaryCube(50), "PLA")
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.volumeCm3").value(125.0))
                .andExpect(jsonPath("$.sizeX").value(50.0))
                .andExpect(jsonPath("$.quote.price").value(79.16))
                .andExpect(jsonPath("$.quote.unitPrice").value(39.58))
                .andExpect(jsonPath("$.quote.margin").doesNotExist())
                .andExpect(jsonPath("$.quote.labourCost").doesNotExist())
                .andExpect(jsonPath("$.shipping.PARCEL_LOCKER").value(14.99))
                .andExpect(jsonPath("$.token").isNotEmpty()));
        long id = quote.get("id").asLong();
        String token = quote.get("token").asText();

        mvc.perform(withJson(asShop(put("/api/v1/public/quotes/" + id), token),
                        Map.of("material", "PETG", "quality", "DRAFT", "infill", 15, "quantity", 1)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.material").value("PETG"))
                .andExpect(jsonPath("$.token").doesNotExist());

        JsonNode ordered = json(mvc.perform(withJson(asShop(post("/api/v1/public/quotes/" + id + "/order"), token),
                lockerCustomer())).andExpect(status().isCreated()));
        String number = ordered.get("number").asText();
        String code = ordered.get("trackingCode").asText();
        assertThat(number).startsWith("D-");
        assertThat(code).hasSize(8);

        mvc.perform(get("/api/v1/public/print-requests/" + number).header("X-Shop-Key", SHOP_KEY).param("code", code))
                .andExpect(jsonPath("$.status").value("NEW"))
                .andExpect(jsonPath("$.customerEmail").doesNotExist());
        mvc.perform(get("/api/v1/public/print-requests/" + number).header("X-Shop-Key", SHOP_KEY).param("code", "ZLYKOD12"))
                .andExpect(status().isNotFound());
        mvc.perform(withJson(asShop(post("/api/v1/public/quotes/" + id + "/order"), token), lockerCustomer()))
                .andExpect(status().isNotFound());
    }

    @Test
    void staffSeeFullBreakdownDownloadModelAndChangeStatus() throws Exception {
        JsonNode quote = json(upload(SHOP_KEY, TestModels.binaryCube(50), "PLA"));
        long id = quote.get("id").asLong();
        mvc.perform(withJson(asShop(post("/api/v1/public/quotes/" + id + "/order"), quote.get("token").asText()),
                lockerCustomer())).andExpect(status().isCreated());

        getAs(OPERATOR, "/api/v1/print-requests")
                .andExpect(jsonPath("$[0].quote.margin").value(20.52))
                .andExpect(jsonPath("$[0].lockerCode").value("WAW01M"))
                .andExpect(jsonPath("$[0].total").value(94.15));
        mvc.perform(get("/api/v1/print-requests/" + id + "/model").with(as(OPERATOR)))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Disposition", org.hamcrest.Matchers.startsWith("attachment")));
        getAs(MANAGER, "/api/v1/dashboard")
                .andExpect(jsonPath("$.alerts[?(@.type == 'PRINT_REQUESTS')]").isNotEmpty());
        patchAs(MANAGER, "/api/v1/print-requests/" + id + "/status", Map.of("status", "ACCEPTED", "note", "Start jutro"))
                .andExpect(jsonPath("$.status").value("ACCEPTED"))
                .andExpect(jsonPath("$.statusChangedBy").value("manager"));
        getAs(WAREHOUSE, "/api/v1/print-requests").andExpect(status().isForbidden());
        getAs(MANAGER, "/api/v1/emails")
                .andExpect(jsonPath("$[0].recipient").value("anna@example.com"))
                .andExpect(jsonPath("$[0].subject").value(org.hamcrest.Matchers.endsWith(": potwierdzone")))
                .andExpect(jsonPath("$[0].body").value(org.hamcrest.Matchers.containsString("Start jutro")))
                .andExpect(jsonPath("$[0].body").value(org.hamcrest.Matchers.containsString("http://localhost:8081/pl/track")))
                .andExpect(jsonPath("$[0].status").value("PENDING"))
                .andExpect(jsonPath("$[1].subject").value(org.hamcrest.Matchers.endsWith("przyjęte")))
                .andExpect(jsonPath("$[1].body").value(org.hamcrest.Matchers.containsString("94,15 zł")));
        getAs(OPERATOR, "/api/v1/emails").andExpect(status().isForbidden());
    }

    @Test
    void draftsAreHiddenFromStaffAndForeignTokensFail() throws Exception {
        JsonNode quote = json(upload(SHOP_KEY, TestModels.binaryCube(30), "PLA"));
        long id = quote.get("id").asLong();

        getAs(OPERATOR, "/api/v1/print-requests").andExpect(jsonPath("$.length()").value(0));
        getAs(OPERATOR, "/api/v1/print-requests/" + id).andExpect(status().isNotFound());
        mvc.perform(withJson(asShop(put("/api/v1/public/quotes/" + id), "cudzy-token"),
                Map.of("material", "PLA", "infill", 20, "quantity", 1))).andExpect(status().isNotFound());
    }

    @Test
    void threeMfFileIsQuotedWithScaleAndMaterialComparison() throws Exception {
        byte[] model = TestModels.simple3mf("millimeter",
                TestModels.cubeObject("1"),
                "<item objectid=\"1\" transform=\"50 0 0 0 50 0 0 0 50 0 0 0\"/>");
        MockMultipartFile file = new MockMultipartFile("file", "kostka.3mf", "model/3mf", model);

        JsonNode quote = json(mvc.perform(multipart("/api/v1/public/quotes").file(file).header("X-Shop-Key", SHOP_KEY)
                        .param("material", "PLA").param("quantity", "2").param("scale", "100"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.quote.price").value(79.16))
                .andExpect(jsonPath("$.quote.readyInDays").value(2))
                .andExpect(jsonPath("$.parts").value(1))
                .andExpect(jsonPath("$.alternatives.PLA").value(79.16))
                .andExpect(jsonPath("$.alternatives.PETG").exists())
                .andExpect(jsonPath("$.alternatives.ABS").doesNotExist()));

        mvc.perform(withJson(asShop(put("/api/v1/public/quotes/" + quote.get("id").asLong()), quote.get("token").asText()),
                        Map.of("material", "PLA", "infill", 20, "quantity", 2, "scale", 50)))
                .andExpect(jsonPath("$.scale").value(50))
                .andExpect(jsonPath("$.sizeX").value(25.0))
                .andExpect(jsonPath("$.volumeCm3").value(15.62))
                .andExpect(jsonPath("$.quote.gramsPerPiece").value(8.6));
    }

    @Test
    void bambuProjectIsQuotedPerPlateAndStudioGetsTemporaryLink() throws Exception {
        MockMultipartFile file = new MockMultipartFile("file", "projekt.3mf", "model/3mf", TestModels.bambuPlates());
        JsonNode quote = json(mvc.perform(multipart("/api/v1/public/quotes").file(file).param("material", "PLA")
                        .param("plate", "2").header("X-Shop-Key", SHOP_KEY))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.plate").value(2))
                .andExpect(jsonPath("$.volumeCm3").value(8.0))
                .andExpect(jsonPath("$.sizeX").value(20.0))
                .andExpect(jsonPath("$.plates.length()").value(2))
                .andExpect(jsonPath("$.plates[0].number").value(1))
                .andExpect(jsonPath("$.plates[0].name").value("Obudowa b"))
                .andExpect(jsonPath("$.plates[0].parts").value(2))
                .andExpect(jsonPath("$.plates[0].sizeX").value(60.0)));
        long id = quote.get("id").asLong();
        String token = quote.get("token").asText();
        double plateTwo = quote.at("/quote/price").asDouble();

        Map<String, Object> all = new HashMap<>(Map.of("material", "PLA", "infill", 20, "quantity", 1));
        JsonNode everything = json(mvc.perform(withJson(asShop(put("/api/v1/public/quotes/" + id), token), all))
                .andExpect(jsonPath("$.plate").doesNotExist())
                .andExpect(jsonPath("$.volumeCm3").value(10.0))
                .andExpect(jsonPath("$.sizeX").value(60.0)));
        assertThat(everything.at("/quote/price").asDouble()).isGreaterThanOrEqualTo(plateTwo);
        all.put("plate", 9);
        mvc.perform(withJson(asShop(put("/api/v1/public/quotes/" + id), token), all))
                .andExpect(status().isConflict());
        all.put("plate", 1);
        mvc.perform(withJson(asShop(put("/api/v1/public/quotes/" + id), token), all))
                .andExpect(jsonPath("$.plate").value(1))
                .andExpect(jsonPath("$.parts").value(2));

        mvc.perform(post("/api/v1/print-requests/" + id + "/model-link").with(as(OPERATOR)))
                .andExpect(status().isNotFound());
        mvc.perform(withJson(asShop(post("/api/v1/public/quotes/" + id + "/order"), token), lockerCustomer()))
                .andExpect(status().isCreated());
        getAs(OPERATOR, "/api/v1/print-requests/" + id)
                .andExpect(jsonPath("$.plate").value(1))
                .andExpect(jsonPath("$.plateName").value("Obudowa b"))
                .andExpect(jsonPath("$.plateCount").value(2));

        JsonNode link = json(mvc.perform(post("/api/v1/print-requests/" + id + "/model-link").with(as(OPERATOR)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.fileName").value(org.hamcrest.Matchers.endsWith("-projekt.3mf"))));
        String path = link.get("path").asText();
        assertThat(path).startsWith("/api/v1/public/model-links/").endsWith("-projekt.3mf");
        byte[] downloaded = mvc.perform(get(path))
                .andExpect(status().isOk())
                .andExpect(header().string("Cache-Control", "no-store"))
                .andExpect(header().string("Content-Disposition", org.hamcrest.Matchers.startsWith("attachment")))
                .andReturn().getResponse().getContentAsByteArray();
        assertThat(downloaded).startsWith((byte) 'P', (byte) 'K');

        String forged = path.replaceFirst("/model-links/[^/]+/", "/model-links/AAAAAAAAAAAAAAAAAAAAAA.AAAA/");
        mvc.perform(get(forged)).andExpect(status().isNotFound());
        mvc.perform(post("/api/v1/print-requests/" + id + "/model-link").with(as(WAREHOUSE)))
                .andExpect(status().isForbidden());
    }

    @Test
    void plateThumbnailsNeedShopKeyAndQuoteTokenOrStaffRole() throws Exception {
        MockMultipartFile file = new MockMultipartFile("file", "projekt.3mf", "model/3mf",
                TestModels.bambuPlatesWithThumbnail());
        JsonNode quote = json(mvc.perform(multipart("/api/v1/public/quotes").file(file).param("material", "PLA")
                        .header("X-Shop-Key", SHOP_KEY))
                .andExpect(jsonPath("$.plates[0].thumbnail").value(true))
                .andExpect(jsonPath("$.plates[1].thumbnail").value(false)));
        long id = quote.get("id").asLong();
        String token = quote.get("token").asText();
        String url = "/api/v1/public/quotes/" + id + "/plates/1/thumbnail";

        byte[] png = mvc.perform(asShop(get(url), token))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Type", "image/png"))
                .andExpect(header().string("X-Content-Type-Options", "nosniff"))
                .andExpect(header().string("Cache-Control", org.hamcrest.Matchers.startsWith("private")))
                .andReturn().getResponse().getContentAsByteArray();
        assertThat(png).startsWith((byte) 0x89, (byte) 'P', (byte) 'N', (byte) 'G');
        mvc.perform(asShop(get("/api/v1/public/quotes/" + id + "/plates/2/thumbnail"), token))
                .andExpect(status().isNotFound());
        mvc.perform(asShop(get(url), "obcy-token")).andExpect(status().isNotFound());
        mvc.perform(get(url).header("X-Quote-Token", token)).andExpect(status().isForbidden());

        mvc.perform(withJson(asShop(post("/api/v1/public/quotes/" + id + "/order"), token), lockerCustomer()))
                .andExpect(status().isCreated());
        mvc.perform(asShop(get(url), token)).andExpect(status().isNotFound());
        getAs(OPERATOR, "/api/v1/print-requests/" + id)
                .andExpect(jsonPath("$.plates[0].number").value(1))
                .andExpect(jsonPath("$.plates[0].thumbnail").value(true))
                .andExpect(jsonPath("$.plates[1].thumbnail").value(false));
        mvc.perform(get("/api/v1/print-requests/" + id + "/plates/1/thumbnail").with(as(OPERATOR)))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Type", "image/png"));
        mvc.perform(get("/api/v1/print-requests/" + id + "/plates/1/thumbnail").with(as(WAREHOUSE)))
                .andExpect(status().isForbidden());
    }

    @Test
    void uploadRequiresShopKeyAndValidModel() throws Exception {
        upload(null, TestModels.binaryCube(20), "PLA").andExpect(status().isForbidden());
        upload(SHOP_KEY, "to nie jest model".getBytes(), "PLA")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value(org.hamcrest.Matchers.containsString("STL")));
        upload(SHOP_KEY, TestModels.binaryCube(300), "PLA")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value(org.hamcrest.Matchers.containsString("stół")));
        upload(SHOP_KEY, TestModels.binaryCube(20), "ABS").andExpect(status().isConflict());
    }

    @Test
    void ownerAndManagerEditPricingAndShopSeesOptions() throws Exception {
        JsonNode pricing = json(getAs(MANAGER, "/api/v1/pricing").andExpect(jsonPath("$.marginPercent").value(35)));
        ((com.fasterxml.jackson.databind.node.ObjectNode) pricing).put("marginPercent", 50);
        ((com.fasterxml.jackson.databind.node.ObjectNode) pricing.get("pricePerKg")).put("ABS", 100);

        putAs(MANAGER, "/api/v1/pricing", pricing).andExpect(jsonPath("$.marginPercent").value(50));
        mvc.perform(get("/api/v1/public/print-options"))
                .andExpect(jsonPath("$.materials.length()").value(5))
                .andExpect(jsonPath("$.shippingPrices.COURIER").value(19.99))
                .andExpect(jsonPath("$.marginPercent").doesNotExist());
        ((com.fasterxml.jackson.databind.node.ObjectNode) pricing).put("energyPricePerKwh", -1);
        putAs(MANAGER, "/api/v1/pricing", pricing)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value(org.hamcrest.Matchers.containsString("prądu")));
        getAs(OPERATOR, "/api/v1/pricing").andExpect(status().isForbidden());
    }
}
