package pl.warstwa.desktop.api;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.net.URI;

/**
 * Gdzie jest serwer Warstwa.
 *
 * @param url       adres, pod którym ta aplikacja woła API
 * @param publicUrl adres serwera widziany z komputera w pracowni, np. dla Bambu Studio, które samo pobiera
 *                  plik modelu; gdy pusty, ten sam co {@code url}
 */
@ConfigurationProperties(prefix = "warstwa.api")
public record ApiProperties(String url, String publicUrl) {

    public ApiProperties {
        url = withoutTrailingSlash(url == null || url.isBlank() ? "http://localhost:8080" : url);
        publicUrl = publicUrl == null || publicUrl.isBlank() ? url : withoutTrailingSlash(publicUrl);
        requireHttp(url);
        requireHttp(publicUrl);
    }

    /** Pełny adres ścieżki zwróconej przez serwer, np. linku do modelu. */
    public String publicAddress(String path) {
        if (path == null || !path.startsWith("/") || path.startsWith("//")) {
            throw new IllegalArgumentException("Serwer zwrócił nieprawidłową ścieżkę");
        }
        return publicUrl + path;
    }

    private static String withoutTrailingSlash(String address) {
        String trimmed = address.trim();
        return trimmed.endsWith("/") ? trimmed.substring(0, trimmed.length() - 1) : trimmed;
    }

    private static void requireHttp(String address) {
        String scheme = URI.create(address).getScheme();
        if (!"http".equals(scheme) && !"https".equals(scheme)) {
            throw new IllegalArgumentException("Adres serwera musi zaczynać się od http:// albo https://: " + address);
        }
    }
}
