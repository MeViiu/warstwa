package pl.warstwa.desktop.api;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.http.converter.json.JacksonJsonHttpMessageConverter;
import org.springframework.web.client.RestClient;
import tools.jackson.databind.json.JsonMapper;
import pl.warstwa.desktop.api.dto.StaffDtos.LoginResult;
import pl.warstwa.desktop.api.dto.StaffDtos.PrintRequest;

import java.io.IOException;
import java.time.Instant;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicReference;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.headerDoesNotExist;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withException;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class WarstwaClientTest {

    private static final String API = "http://serwer:8080";

    private final AtomicReference<String> token = new AtomicReference<>("tajny-token");
    private MockRestServiceServer server;
    private WarstwaClient client;

    @BeforeEach
    void setUp() {
        JsonMapper json = ApiJson.mapper();
        RestClient.Builder builder = RestClient.builder()
                .configureMessageConverters(converters -> converters.registerDefaults().withJsonConverter(new JacksonJsonHttpMessageConverter(json)));
        server = MockRestServiceServer.bindTo(builder).build();
        client = new WarstwaClient(new ApiTransport(builder, new ApiProperties(API, null), () -> Optional.ofNullable(token.get()), json));
    }

    private static String problem(String detail) {
        return "{\"type\":\"about:blank\",\"status\":409,\"detail\":\"" + detail + "\"}";
    }

    @Test
    void loginSendsNoTokenAndReadsResult() {
        server.expect(requestTo(API + "/api/v1/auth/login")).andExpect(method(HttpMethod.POST))
                .andExpect(headerDoesNotExist("Authorization"))
                .andExpect(content().json("{\"username\":\"anna\",\"password\":\"haslo\"}"))
                .andRespond(withSuccess("{\"token\":\"t\",\"expiresAt\":\"2026-11-07T12:00:00Z\",\"username\":\"anna\","
                        + "\"fullName\":\"Anna Nowak\",\"role\":\"MANAGER\",\"nowePole\":1}", MediaType.APPLICATION_JSON));

        LoginResult result = client.login("anna", "haslo");

        assertThat(result.role()).isEqualTo("MANAGER");
        assertThat(result.expiresAt()).isEqualTo(Instant.parse("2026-11-07T12:00:00Z"));
        server.verify();
    }

    @Test
    void wrongPasswordAndLockoutShowServerMessage() {
        server.expect(requestTo(API + "/api/v1/auth/login"))
                .andRespond(withStatus(HttpStatus.UNAUTHORIZED).contentType(MediaType.APPLICATION_PROBLEM_JSON)
                        .body(problem("Nieprawidłowy login lub hasło")));
        server.expect(requestTo(API + "/api/v1/auth/login"))
                .andRespond(withStatus(HttpStatus.TOO_MANY_REQUESTS).contentType(MediaType.APPLICATION_PROBLEM_JSON)
                        .body(problem("Konto zablokowane na 15 minut")));

        assertThatThrownBy(() -> client.login("anna", "zle")).isExactlyInstanceOf(ApiException.class)
                .hasMessage("Nieprawidłowy login lub hasło");
        assertThatThrownBy(() -> client.login("anna", "zle")).hasMessage("Konto zablokowane na 15 minut")
                .extracting(e -> ((ApiException) e).status()).isEqualTo(429);
    }

    @Test
    void staffCallsCarryBearerTokenAndReadPlates() {
        server.expect(requestTo(API + "/api/v1/print-requests/5")).andExpect(header("Authorization", "Bearer tajny-token"))
                .andRespond(withSuccess("{\"id\":5,\"number\":\"D-2611-0001\",\"status\":\"NEW\",\"plate\":2,"
                        + "\"plateName\":\"Obudowa\",\"plateCount\":3,\"sizeX\":20.5}", MediaType.APPLICATION_JSON));

        PrintRequest request = client.printRequest(5);

        assertThat(request.singlePlate()).isTrue();
        assertThat(request.plateName()).isEqualTo("Obudowa");
        assertThat(request.plateCount()).isEqualTo(3);
    }

    @Test
    void statusChangeAndModelLinkArePostedForTheRightRequest() {
        server.expect(requestTo(API + "/api/v1/print-requests/5/status")).andExpect(method(HttpMethod.PATCH))
                .andExpect(content().json("{\"status\":\"REJECTED\",\"note\":\"Model jest za cienki\"}"))
                .andRespond(withSuccess("{\"id\":5,\"status\":\"REJECTED\"}", MediaType.APPLICATION_JSON));
        server.expect(requestTo(API + "/api/v1/print-requests/5/model-link")).andExpect(method(HttpMethod.POST))
                .andRespond(withSuccess("{\"path\":\"/api/v1/public/model-links/abc/D-1-projekt.3mf\","
                        + "\"fileName\":\"D-1-projekt.3mf\"}", MediaType.APPLICATION_JSON));
        server.expect(requestTo(API + "/api/v1/orders/9/status")).andExpect(method(HttpMethod.PATCH))
                .andExpect(content().json("{\"status\":\"SHIPPED\"}"))
                .andRespond(withSuccess("{\"id\":9,\"status\":\"SHIPPED\"}", MediaType.APPLICATION_JSON));

        assertThat(client.changePrintStatus(5, "REJECTED", "Model jest za cienki").status()).isEqualTo("REJECTED");
        assertThat(client.modelLink(5).fileName()).isEqualTo("D-1-projekt.3mf");
        assertThat(client.changeOrderStatus(9, "SHIPPED").status()).isEqualTo("SHIPPED");
        server.verify();
    }

    @Test
    void expiredTokenMeansLoginAgain() {
        server.expect(requestTo(API + "/api/v1/orders")).andRespond(withStatus(HttpStatus.UNAUTHORIZED));

        assertThatThrownBy(() -> client.orders()).isInstanceOf(SessionExpiredException.class);
        token.set(null);
        assertThatThrownBy(() -> client.products()).isInstanceOf(SessionExpiredException.class);
    }

    @Test
    void serverErrorsBecomeReadableMessages() {
        server.expect(requestTo(API + "/api/v1/materials")).andRespond(withStatus(HttpStatus.FORBIDDEN));
        server.expect(requestTo(API + "/api/v1/orders/1")).andRespond(withStatus(HttpStatus.NOT_FOUND));
        server.expect(requestTo(API + "/api/v1/orders/1/status")).andRespond(withStatus(HttpStatus.CONFLICT)
                .contentType(MediaType.APPLICATION_PROBLEM_JSON).body(problem("Nie można zmienić statusu")));
        server.expect(requestTo(API + "/api/v1/dashboard")).andRespond(withStatus(HttpStatus.INTERNAL_SERVER_ERROR)
                .body("<html>stack trace</html>"));
        server.expect(requestTo(API + "/api/v1/products")).andRespond(withException(new IOException("refused")));

        assertThatThrownBy(() -> client.materials()).hasMessageContaining("rola nie ma dostępu");
        assertThatThrownBy(() -> client.order(1)).hasMessageContaining("Nie znaleziono");
        assertThatThrownBy(() -> client.changeOrderStatus(1, "PAID")).hasMessage("Nie można zmienić statusu");
        assertThatThrownBy(() -> client.dashboard()).hasMessage("Błąd serwera (500). Spróbuj ponownie za chwilę.");
        assertThatThrownBy(() -> client.products()).hasMessageContaining("nie odpowiada")
                .extracting(e -> ((ApiException) e).status()).isEqualTo(0);
    }

    @Test
    void emptyListsAndModelBytes() {
        server.expect(requestTo(API + "/api/v1/print-requests")).andRespond(withSuccess("[]", MediaType.APPLICATION_JSON));
        server.expect(requestTo(API + "/api/v1/print-requests/5/model"))
                .andRespond(withSuccess(new byte[]{'P', 'K', 3, 4}, MediaType.APPLICATION_OCTET_STREAM));

        assertThat(client.printRequests()).isEmpty();
        assertThat(client.model(5)).startsWith((byte) 'P', (byte) 'K');
    }
}
