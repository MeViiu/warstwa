package pl.warstwa.desktop.api;

import org.springframework.core.ParameterizedTypeReference;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpRequest;
import org.springframework.http.MediaType;
import org.springframework.http.client.ClientHttpResponse;
import org.springframework.stereotype.Component;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;

import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

/**
 * Połączenie z serwerem Warstwa, wspólne dla klientów poszczególnych części aplikacji. Dokleja token
 * pracownika i zamienia błędy serwera na {@link ApiException} z komunikatem do pokazania
 * (razem z opisami błędnych pól formularza), bez szczegółów technicznych.
 */
@Component
public class ApiTransport {

    private static final String LOGIN_PATH = "/api/v1/auth/login";

    private final RestClient rest;
    private final TokenSource tokens;
    private final ObjectMapper json;

    public ApiTransport(RestClient.Builder builder, ApiProperties properties, TokenSource tokens, ObjectMapper json) {
        this.rest = builder.baseUrl(properties.url())
                .defaultHeader(HttpHeaders.ACCEPT, MediaType.APPLICATION_JSON_VALUE)
                .defaultStatusHandler(status -> status.isError(), this::fail)
                .build();
        this.tokens = tokens;
        this.json = json;
    }

    /** Zapytanie bez tokenu (logowanie). */
    public <T> T anonymousPost(String uri, Object body, Class<T> type) {
        return call(() -> rest.post().uri(uri).contentType(MediaType.APPLICATION_JSON).body(body)
                .retrieve().body(type));
    }

    public <T> T get(String uri, Class<T> type, Object... vars) {
        return call(() -> rest.get().uri(uri, vars).header(HttpHeaders.AUTHORIZATION, bearer())
                .retrieve().body(type));
    }

    /** Lista; brak treści odpowiedzi to pusta lista. */
    public <T> List<T> list(String uri, ParameterizedTypeReference<List<T>> type, Object... vars) {
        List<T> items = call(() -> rest.get().uri(uri, vars).header(HttpHeaders.AUTHORIZATION, bearer())
                .retrieve().body(type));
        return items == null ? List.of() : items;
    }

    /** POST, PUT albo PATCH z treścią JSON (albo bez treści, gdy {@code body} jest null). */
    public <T> T send(HttpMethod method, String uri, Object body, Class<T> type, Object... vars) {
        return call(() -> {
            RestClient.RequestBodySpec request = rest.method(method).uri(uri, vars)
                    .header(HttpHeaders.AUTHORIZATION, bearer());
            if (body != null) {
                request.contentType(MediaType.APPLICATION_JSON).body(body);
            }
            return request.retrieve().body(type);
        });
    }

    public <T> List<T> sendForList(HttpMethod method, String uri, ParameterizedTypeReference<List<T>> type,
                                   Object... vars) {
        List<T> items = call(() -> rest.method(method).uri(uri, vars).header(HttpHeaders.AUTHORIZATION, bearer())
                .retrieve().body(type));
        return items == null ? List.of() : items;
    }

    public void delete(String uri, Object... vars) {
        call(() -> rest.delete().uri(uri, vars).header(HttpHeaders.AUTHORIZATION, bearer())
                .retrieve().toBodilessEntity());
    }

    /** Plik (model, CSV, zdjęcie) jako bajty. */
    public byte[] bytes(String uri, MediaType accept, Object... vars) {
        byte[] body = call(() -> rest.get().uri(uri, vars).header(HttpHeaders.AUTHORIZATION, bearer())
                .accept(accept, MediaType.ALL).retrieve().body(byte[].class));
        return body == null ? new byte[0] : body;
    }

    /** Wysłanie pliku jako {@code multipart/form-data} w polu {@code file}. */
    public <T> List<T> upload(String uri, String fileName, byte[] content, ParameterizedTypeReference<List<T>> type,
                              Object... vars) {
        MultiValueMap<String, Object> form = new LinkedMultiValueMap<>();
        form.add("file", new ByteArrayResource(content) {
            @Override
            public String getFilename() {
                return fileName;
            }
        });
        List<T> items = call(() -> rest.post().uri(uri, vars).header(HttpHeaders.AUTHORIZATION, bearer())
                .contentType(MediaType.MULTIPART_FORM_DATA).body(form).retrieve().body(type));
        return items == null ? List.of() : items;
    }

    private String bearer() {
        return "Bearer " + tokens.token().orElseThrow(SessionExpiredException::new);
    }

    private static <T> T call(Supplier<T> request) {
        try {
            return request.get();
        } catch (ResourceAccessException e) {
            throw new ApiException(0, "Serwer Warstwa nie odpowiada. Sprawdź, czy jest uruchomiony i czy masz połączenie z siecią pracowni.");
        }
    }

    private void fail(HttpRequest request, ClientHttpResponse response) throws IOException {
        int status = response.getStatusCode().value();
        Problem problem = problem(response);
        boolean login = request.getURI().getPath().endsWith(LOGIN_PATH);
        if (status == 401 && !login) {
            throw new SessionExpiredException();
        }
        String detail = problem.message();
        throw new ApiException(status, switch (status) {
            case 401 -> detail != null ? detail : "Nieprawidłowy login lub hasło";
            case 403 -> "Twoja rola nie ma dostępu do tej funkcji";
            case 404 -> detail != null ? detail : "Nie znaleziono. Ktoś mógł to właśnie usunąć – odśwież listę.";
            case 400, 409, 413, 415, 422, 429 -> detail != null ? detail : "Serwer odrzucił zmianę";
            default -> "Błąd serwera (" + status + "). Spróbuj ponownie za chwilę.";
        });
    }

    /** Komunikat i błędy pól z odpowiedzi serwera (ProblemDetail); puste, gdy nie da się ich odczytać. */
    private Problem problem(ClientHttpResponse response) {
        try {
            JsonNode body = json.readTree(response.getBody());
            if (body == null || !body.isObject()) {
                return new Problem(null, List.of());
            }
            JsonNode detail = body.get("detail");
            List<String> fields = new ArrayList<>();
            JsonNode errors = body.get("errors");
            if (errors != null && errors.isObject()) {
                for (Map.Entry<String, JsonNode> error : errors.properties()) {
                    fields.add(FieldNames.label(error.getKey()) + ": " + error.getValue().asString());
                }
            }
            return new Problem(detail == null || detail.isNull() || detail.asString().isBlank() ? null : detail.asString(),
                    fields);
        } catch (IOException | RuntimeException e) {
            return new Problem(null, List.of());
        }
    }

    private record Problem(String detail, List<String> fields) {

        String message() {
            if (fields.isEmpty()) {
                return detail;
            }
            return (detail == null ? "Popraw zaznaczone pola" : detail) + " – " + String.join("; ", fields);
        }
    }
}
