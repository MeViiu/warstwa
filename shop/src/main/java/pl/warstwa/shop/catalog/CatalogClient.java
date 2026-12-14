package pl.warstwa.shop.catalog;

import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.util.List;
import java.util.Optional;

/** Jedyne miejsce, w którym sklep rozmawia z serwerem Warstwa. Sklep nie ma dostępu do bazy danych. */
@Component
public class CatalogClient {

    private static final ParameterizedTypeReference<List<CatalogProduct>> PRODUCT_LIST = new ParameterizedTypeReference<>() {
    };

    private final RestClient rest;

    public CatalogClient(RestClient warstwaApi) {
        this.rest = warstwaApi;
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
}
