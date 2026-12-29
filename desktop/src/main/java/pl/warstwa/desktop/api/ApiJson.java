package pl.warstwa.desktop.api;

import tools.jackson.databind.DeserializationFeature;
import tools.jackson.databind.json.JsonMapper;

/**
 * Odczyt JSON z serwera jest tolerancyjny: brak pola liczbowego albo logicznego (np. gdy serwer jest
 * w innej wersji niż aplikacja) daje wartość domyślną zamiast błędu. Jackson 3 domyślnie ignoruje
 * nieznane pola, ale odrzuca brakujące pola typów prostych, więc to jedno ustawienie trzeba wyłączyć.
 */
public final class ApiJson {

    private ApiJson() {
    }

    public static JsonMapper.Builder tolerant(JsonMapper.Builder builder) {
        return builder.disable(DeserializationFeature.FAIL_ON_NULL_FOR_PRIMITIVES);
    }

    public static JsonMapper mapper() {
        return tolerant(JsonMapper.builder()).build();
    }
}
