package pl.warstwa.shop.print;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.HttpRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.http.client.ClientHttpResponse;
import org.springframework.stereotype.Component;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestClient;
import pl.warstwa.shop.catalog.ApiProblems;
import pl.warstwa.shop.config.ShopProperties;
import pl.warstwa.shop.print.PrintModels.CustomerRequest;
import pl.warstwa.shop.print.PrintModels.OrderedPrint;
import pl.warstwa.shop.print.PrintModels.PrintOptions;
import pl.warstwa.shop.print.PrintModels.QuoteOptions;
import pl.warstwa.shop.print.PrintModels.QuoteView;
import pl.warstwa.shop.print.PrintModels.Tracking;

import java.io.IOException;
import java.util.Optional;

/**
 * Druk na zamówienie przez publiczne API serwera Warstwa. Klucz sklepu i klucz szkicu wyceny
 * zna tylko serwer sklepu; przeglądarka widzi wyłącznie numer wyceny.
 */
@Component
public class PrintClient {

    private static final String KEY_HEADER = "X-Shop-Key";
    private static final String TOKEN_HEADER = "X-Quote-Token";

    private final RestClient rest;
    private final String apiKey;
    private final ObjectMapper objectMapper;

    public PrintClient(RestClient warstwaApi, ShopProperties properties, ObjectMapper objectMapper) {
        this.rest = warstwaApi;
        this.apiKey = properties.apiKey() == null ? "" : properties.apiKey();
        this.objectMapper = objectMapper;
    }

    public PrintOptions options() {
        return rest.get().uri("/api/v1/public/print-options").retrieve().body(PrintOptions.class);
    }

    public QuoteView createQuote(String fileName, byte[] model, QuoteOptions options) {
        MultiValueMap<String, Object> form = new LinkedMultiValueMap<>();
        form.add("file", new ByteArrayResource(model) {
            @Override
            public String getFilename() {
                return fileName;
            }
        });
        form.add("material", options.material());
        form.add("quality", options.quality());
        form.add("infill", String.valueOf(options.infill()));
        form.add("quantity", String.valueOf(options.quantity()));
        form.add("scale", String.valueOf(options.scale()));
        if (options.plate() != null) {
            form.add("plate", String.valueOf(options.plate()));
        }
        if (options.color() != null) {
            form.add("color", options.color());
        }
        return rest.post().uri("/api/v1/public/quotes")
                .header(KEY_HEADER, apiKey)
                .contentType(MediaType.MULTIPART_FORM_DATA)
                .body(form)
                .retrieve()
                .onStatus(HttpStatusCode::is4xxClientError, this::reject)
                .body(QuoteView.class);
    }

    public QuoteView requote(long id, String token, QuoteOptions options) {
        return rest.put().uri("/api/v1/public/quotes/{id}", id)
                .header(KEY_HEADER, apiKey).header(TOKEN_HEADER, token)
                .contentType(MediaType.APPLICATION_JSON)
                .body(options)
                .retrieve()
                .onStatus(HttpStatusCode::is4xxClientError, this::reject)
                .body(QuoteView.class);
    }

    /** Podgląd płyty projektu (PNG przygotowany przez serwer Warstwa); {@link QuoteNotFoundException}, gdy go nie ma. */
    public byte[] plateThumbnail(long id, String token, int plate) {
        return rest.get().uri("/api/v1/public/quotes/{id}/plates/{plate}/thumbnail", id, plate)
                .header(KEY_HEADER, apiKey).header(TOKEN_HEADER, token)
                .accept(MediaType.IMAGE_PNG)
                .retrieve()
                .onStatus(HttpStatusCode::is4xxClientError, this::reject)
                .body(byte[].class);
    }

    /** Szkic wyceny; {@link QuoteNotFoundException}, gdy wygasł lub został już zamówiony. */
    public QuoteView quote(long id, String token) {
        return rest.get().uri("/api/v1/public/quotes/{id}", id)
                .header(KEY_HEADER, apiKey).header(TOKEN_HEADER, token)
                .retrieve()
                .onStatus(HttpStatusCode::is4xxClientError, this::reject)
                .body(QuoteView.class);
    }

    public OrderedPrint order(long id, String token, CustomerRequest customer) {
        return rest.post().uri("/api/v1/public/quotes/{id}/order", id)
                .header(KEY_HEADER, apiKey).header(TOKEN_HEADER, token)
                .contentType(MediaType.APPLICATION_JSON)
                .body(customer)
                .retrieve()
                .onStatus(HttpStatusCode::is4xxClientError, this::reject)
                .body(OrderedPrint.class);
    }

    /** Status zlecenia albo pusto, gdy numer lub kod się nie zgadza. */
    public Optional<Tracking> track(String number, String code) {
        try {
            return Optional.ofNullable(rest.get()
                    .uri(uri -> uri.path("/api/v1/public/print-requests/{number}").queryParam("code", code).build(number))
                    .header(KEY_HEADER, apiKey)
                    .retrieve()
                    .onStatus(status -> status.value() == HttpStatus.NOT_FOUND.value(), (request, response) -> {
                        throw new QuoteNotFoundException();
                    })
                    .body(Tracking.class));
        } catch (QuoteNotFoundException e) {
            return Optional.empty();
        }
    }

    private void reject(HttpRequest request, ClientHttpResponse response) throws IOException {
        if (response.getStatusCode().value() == HttpStatus.NOT_FOUND.value()) {
            throw new QuoteNotFoundException();
        }
        throw new QuoteRejectedException(ApiProblems.detail(objectMapper, response.getBody().readAllBytes()));
    }
}
