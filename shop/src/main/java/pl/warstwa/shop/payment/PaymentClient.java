package pl.warstwa.shop.payment;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.http.HttpRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.http.client.ClientHttpResponse;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import pl.warstwa.shop.catalog.ApiProblems;
import pl.warstwa.shop.config.ShopProperties;

import java.io.IOException;
import java.math.BigDecimal;
import java.util.Map;

/** Płatności online przez serwer Warstwa. Kwotę zawsze liczy serwer, nie sklep ani przeglądarka. */
@Component
public class PaymentClient {

    private static final String KEY_HEADER = "X-Shop-Key";

    private final RestClient rest;
    private final String apiKey;
    private final ObjectMapper objectMapper;

    public PaymentClient(RestClient warstwaApi, ShopProperties properties, ObjectMapper objectMapper) {
        this.rest = warstwaApi;
        this.apiKey = properties.apiKey() == null ? "" : properties.apiKey();
        this.objectMapper = objectMapper;
    }

    public Started payOrder(String number, String language) {
        return rest.post().uri(uri -> uri.path("/api/v1/public/orders/{number}/payment").queryParam("lang", language)
                        .build(number))
                .header(KEY_HEADER, apiKey).retrieve()
                .onStatus(HttpStatusCode::is4xxClientError, this::reject)
                .body(Started.class);
    }

    public Started payPrint(String number, String code, String language) {
        return rest.post().uri(uri -> uri.path("/api/v1/public/print-requests/{number}/payment")
                        .queryParam("code", code).queryParam("lang", language).build(number))
                .header(KEY_HEADER, apiKey).retrieve()
                .onStatus(HttpStatusCode::is4xxClientError, this::reject)
                .body(Started.class);
    }

    public PaymentView status(String publicId) {
        return rest.get().uri("/api/v1/public/payments/{id}", publicId)
                .header(KEY_HEADER, apiKey).retrieve()
                .onStatus(HttpStatusCode::is4xxClientError, this::reject)
                .body(PaymentView.class);
    }

    public PaymentView sandbox(String publicId, boolean paid) {
        return rest.post().uri("/api/v1/public/payments/{id}/sandbox", publicId)
                .header(KEY_HEADER, apiKey).contentType(MediaType.APPLICATION_JSON).body(Map.of("paid", paid))
                .retrieve()
                .onStatus(HttpStatusCode::is4xxClientError, this::reject)
                .body(PaymentView.class);
    }

    private void reject(HttpRequest request, ClientHttpResponse response) throws IOException {
        if (response.getStatusCode().value() == HttpStatus.NOT_FOUND.value()) {
            throw new PaymentNotFoundException();
        }
        throw new PaymentRejectedException(ApiProblems.detail(objectMapper, response.getBody().readAllBytes()));
    }

    /** Dokąd skierować klienta: do operatora albo na testową stronę płatności. */
    public record Started(String publicId, String redirectUrl) {
    }

    public record PaymentView(String publicId, String kind, String reference, BigDecimal amount, String status,
                              boolean sandbox, BigDecimal refundedAmount) {

        /** Zapłacone, także gdy później zwróciliśmy pieniądze (w części albo w całości). */
        public boolean paid() {
            return "PAID".equals(status) || "REFUNDED".equals(status);
        }

        public boolean hasRefund() {
            return refundedAmount != null && refundedAmount.signum() > 0;
        }

        public boolean failed() {
            return "FAILED".equals(status);
        }

        public boolean forPrint() {
            return "PRINT_REQUEST".equals(kind);
        }
    }
}
