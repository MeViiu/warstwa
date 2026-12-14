package pl.warstwa.shop.web;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import pl.warstwa.shop.payment.PaymentClient;
import pl.warstwa.shop.payment.PaymentClient.PaymentView;
import pl.warstwa.shop.payment.PaymentNotFoundException;
import pl.warstwa.shop.payment.PaymentRejectedException;

import java.math.BigDecimal;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Strony płatności: wynik, ponowienie, płatność testowa i opłacenie zlecenia druku ze śledzenia. */
@SpringBootTest(properties = "warstwa.shop.api-url=http://localhost:1")
@AutoConfigureMockMvc
class PaymentPagesIntegrationTest {

    private static final String ID = "5f0c2b1e-3a4d-4e5f-8a9b-0c1d2e3f4a5b";

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private PaymentClient payments;

    private static PaymentView view(String kind, String status, boolean sandbox) {
        return new PaymentView(ID, kind, "W-2611-0042", new BigDecimal("79.16"), status, sandbox, BigDecimal.ZERO);
    }

    @Test
    void paidPendingAndFailedPagesExplainTheState() throws Exception {
        when(payments.status(ID)).thenReturn(view("ORDER", "PAID", false));
        mvc.perform(get("/pl/pay/" + ID))
                .andExpect(content().string(containsString("Płatność przyjęta")))
                .andExpect(content().string(containsString("79,16 zł")));

        when(payments.status(ID)).thenReturn(view("ORDER", "PENDING", false));
        mvc.perform(get("/en/pay/" + ID))
                .andExpect(content().string(containsString("Waiting for payment confirmation")))
                .andExpect(content().string(containsString("data-auto-refresh")));

        when(payments.status(ID)).thenReturn(view("ORDER", "FAILED", false));
        mvc.perform(get("/pl/pay/" + ID)).andExpect(content().string(containsString("Spróbuj ponownie")));
    }

    @Test
    void refundedPaymentStillShowsPaidWithRefundNote() throws Exception {
        when(payments.status(ID)).thenReturn(new PaymentView(ID, "ORDER", "W-2611-0042", new BigDecimal("79.16"),
                "REFUNDED", false, new BigDecimal("79.16")));

        mvc.perform(get("/pl/pay/" + ID))
                .andExpect(content().string(containsString("Płatność przyjęta")))
                .andExpect(content().string(containsString("Zwróciliśmy 79,16 zł")));
        mvc.perform(get("/en/pay/" + ID))
                .andExpect(content().string(containsString("We have refunded")));
    }

    @Test
    void retryStartsNewPaymentForTheSameOrder() throws Exception {
        when(payments.status(ID)).thenReturn(view("ORDER", "FAILED", false));
        when(payments.payOrder("W-2611-0042", "pl")).thenReturn(new PaymentClient.Started("n", "https://checkout.stripe.com/x"));

        mvc.perform(post("/pl/pay/" + ID + "/retry").with(csrf())).andExpect(redirectedUrl("https://checkout.stripe.com/x"));

        when(payments.status(ID)).thenReturn(view("PRINT_REQUEST", "FAILED", false));
        mvc.perform(post("/pl/pay/" + ID + "/retry").with(csrf())).andExpect(redirectedUrl("/pl/track"));
    }

    @Test
    void sandboxPageExistsOnlyForTestPayments() throws Exception {
        when(payments.status(ID)).thenReturn(view("ORDER", "PENDING", true));
        mvc.perform(get("/pl/pay/" + ID + "/sandbox"))
                .andExpect(content().string(containsString("TRYB TESTOWY")))
                .andExpect(content().string(not(containsString("type=\"password\""))));
        mvc.perform(post("/pl/pay/" + ID + "/sandbox").with(csrf()).param("paid", "true"))
                .andExpect(redirectedUrl("/pl/pay/" + ID));
        verify(payments).sandbox(ID, true);

        when(payments.status(ID)).thenReturn(view("ORDER", "PENDING", false));
        mvc.perform(get("/pl/pay/" + ID + "/sandbox")).andExpect(status().isNotFound());
    }

    @Test
    void unknownOrMalformedPaymentIdsAreNotFound() throws Exception {
        when(payments.status(ID)).thenThrow(new PaymentNotFoundException());

        mvc.perform(get("/pl/pay/" + ID)).andExpect(status().isNotFound());
        mvc.perform(get("/pl/pay/123")).andExpect(status().isNotFound());
        verify(payments, never()).status("123");
    }

    @Test
    void printRequestIsPaidFromTrackingPage() throws Exception {
        when(payments.payPrint("D-2611-0001", "ABCD2345", "pl"))
                .thenReturn(new PaymentClient.Started("p", "https://checkout.stripe.com/p"));
        when(payments.payPrint("D-2611-0001", "ZLY", "pl")).thenThrow(new PaymentRejectedException(
                "Zlecenie można opłacić po potwierdzeniu przez pracownię"));

        mvc.perform(post("/pl/track/pay").with(csrf()).param("number", "D-2611-0001").param("code", "ABCD2345"))
                .andExpect(redirectedUrl("https://checkout.stripe.com/p"));
        mvc.perform(post("/pl/track/pay").with(csrf()).param("number", "D-2611-0001").param("code", "ZLY"))
                .andExpect(content().string(containsString("po potwierdzeniu przez pracownię")));
        mvc.perform(post("/pl/track/pay").param("number", "D-2611-0001").param("code", "ABCD2345"))
                .andExpect(status().isForbidden());
    }
}
