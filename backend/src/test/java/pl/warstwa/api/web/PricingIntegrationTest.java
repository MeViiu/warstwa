package pl.warstwa.api.web;

import org.junit.jupiter.api.Test;
import pl.warstwa.api.IntegrationTestBase;
import pl.warstwa.api.domain.quote.PricingValues;

import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static pl.warstwa.api.domain.employee.Role.MANAGER;
import static pl.warstwa.api.domain.employee.Role.OPERATOR;
import static pl.warstwa.api.domain.employee.Role.OWNER;
import static pl.warstwa.api.domain.employee.Role.SALES;

class PricingIntegrationTest extends IntegrationTestBase {

    @SuppressWarnings("unchecked")
    private static java.util.Map<String, Object> defaultsAsJson() {
        return new java.util.HashMap<>(new com.fasterxml.jackson.databind.ObjectMapper().convertValue(PricingValues.defaults(), java.util.Map.class));
    }

    @Test
    void ownerReadsDefaultPricing() throws Exception {
        getAs(OWNER, "/api/v1/pricing")
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.marginPercent").value(35))
                .andExpect(jsonPath("$.pricePerKg.PLA").value(90))
                .andExpect(jsonPath("$.shippingPrices.PARCEL_LOCKER").value(14.99));
    }

    @Test
    void ownerChangesPricingAndOthersAreRefused() throws Exception {
        java.util.Map<String, Object> body = defaultsAsJson();
        body.put("marginPercent", 50);

        putAs(OWNER, "/api/v1/pricing", body).andExpect(status().isOk()).andExpect(jsonPath("$.marginPercent").value(50));
        getAs(MANAGER, "/api/v1/pricing").andExpect(jsonPath("$.marginPercent").value(50));

        getAs(OPERATOR, "/api/v1/pricing").andExpect(status().isForbidden());
        putAs(SALES, "/api/v1/pricing", body).andExpect(status().isForbidden());
    }

    @Test
    void invalidPricingIsRejected() throws Exception {
        java.util.Map<String, Object> body = defaultsAsJson();
        body.put("marginPercent", -1);

        putAs(OWNER, "/api/v1/pricing", body).andExpect(status().isBadRequest());
    }
}
