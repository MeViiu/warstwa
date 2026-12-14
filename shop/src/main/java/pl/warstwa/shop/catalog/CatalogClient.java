package pl.warstwa.shop.catalog;

import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import pl.warstwa.shop.config.ShopProperties;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.util.List;
import java.util.Optional;

/** Jedyne miejsce, w którym sklep rozmawia z serwerem Warstwa. Sklep nie ma dostępu do bazy danych. */
@Component
public class CatalogClient {

    private static final ParameterizedTypeReference<List<CatalogProduct>> PRODUCT_LIST = new ParameterizedTypeReference<>() {
    };

    private static final String KEY_HEADER = "X-Shop-Key";

    private final RestClient rest;
    private final String apiKey;
    private final ObjectMapper objectMapper;

    public CatalogClient(RestClient warstwaApi, ShopProperties properties, ObjectMapper objectMapper) {
        this.rest = warstwaApi;
        this.apiKey = properties.apiKey() == null ? "" : properties.apiKey();
        this.objectMapper = objectMapper;
    }

    public List<CatalogProduct> products() {
        List<CatalogProduct> products = rest.get().uri("/api/v1/public/products").retrieve().body(PRODUCT_LIST);
        return products == null ? List.of() : products;
    }

    public Optional<CatalogProduct> product(String sku) {
        return products().stream().filter(product -> product.sku().equalsIgnoreCase(sku)).findFirst();
    }

    /** Zdjęcie produktu (JPEG przetworzony przez serwer) albo pusto, gdy go nie ma lub produkt wycofano. */
    public Optional<byte[]> image(long imageId, boolean thumbnail) {
        return Optional.ofNullable(rest.get()
                .uri(uri -> uri.path("/api/v1/public/images/{id}").queryParam("size", thumbnail ? "thumb" : "large")
                        .build(imageId))
                .retrieve()
                .onStatus(status -> status.value() == HttpStatus.NOT_FOUND.value(), (httpRequest, response) -> {
                    throw new ImageNotFoundException();
                })
                .body(byte[].class));
    }

    public PlacedOrder placeOrder(OrderRequest request) {
        return rest.post()
                .uri("/api/v1/public/orders")
                .header(KEY_HEADER, apiKey)
                .contentType(MediaType.APPLICATION_JSON)
                .body(request)
                .retrieve()
                .onStatus(HttpStatusCode::is4xxClientError, (httpRequest, response) -> {
                    throw new OrderRejectedException(ApiProblems.detail(objectMapper, response.getBody().readAllBytes()));
                })
                .body(PlacedOrder.class);
    }
}
