package pl.warstwa.shop.web;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import pl.warstwa.shop.print.PrintClient;
import pl.warstwa.shop.print.PrintModels.CustomerRequest;
import pl.warstwa.shop.print.PrintModels.OrderedPrint;
import pl.warstwa.shop.print.PrintModels.Plate;
import pl.warstwa.shop.print.PrintModels.PrintOptions;
import pl.warstwa.shop.print.PrintModels.Quote;
import pl.warstwa.shop.print.PrintModels.QuoteOptions;
import pl.warstwa.shop.print.PrintModels.QuoteView;
import pl.warstwa.shop.print.PrintModels.Tracking;
import pl.warstwa.shop.print.QuoteNotFoundException;
import pl.warstwa.shop.print.QuoteRejectedException;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Strony druku z pliku: wycena, zmiana opcji, zamówienie i śledzenie, z atrapą serwera Warstwa. */
@SpringBootTest(properties = "warstwa.shop.api-url=http://localhost:1")
@AutoConfigureMockMvc
class PrintPagesIntegrationTest {

    private static final PrintOptions OPTIONS = new PrintOptions(List.of("PLA", "PETG"),
            List.of("DRAFT", "STANDARD", "FINE"), 10, 100, 50, 10, 400,
            Map.of("PARCEL_LOCKER", new BigDecimal("14.99"), "COURIER", new BigDecimal("19.99"), "PICKUP", BigDecimal.ZERO),
            new BigDecimal("200"), 256, 256, 256);
    private static final QuoteView QUOTE = new QuoteView(7L, "tajny-token", "smok.stl", new BigDecimal("125.00"),
            50, 50, 50, "PLA", "STANDARD", 20, 2, null, 100, 1,
            new Quote(new BigDecimal("68.2"), new BigDecimal("5.89"), false, new BigDecimal("79.16"), new BigDecimal("39.58"), 2),
            Map.of("PARCEL_LOCKER", new BigDecimal("14.99"), "COURIER", new BigDecimal("19.99"), "PICKUP", BigDecimal.ZERO),
            Map.of("PLA", new BigDecimal("79.16"), "PETG", new BigDecimal("81.20")), null, List.of());

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private PrintClient client;

    private final MockHttpSession session = new MockHttpSession();

    @BeforeEach
    void serverAnswers() {
        when(client.options()).thenReturn(OPTIONS);
        when(client.createQuote(eq("smok.stl"), any(), any(QuoteOptions.class))).thenReturn(QUOTE);
        when(client.quote(7L, "tajny-token")).thenReturn(QUOTE);
    }

    private static MockMultipartFile stl(String name) {
        return new MockMultipartFile("file", name, "application/octet-stream", new byte[]{1, 2, 3});
    }

    private void uploadQuote() throws Exception {
        mvc.perform(multipart("/pl/print").file(stl("smok.stl")).param("material", "PLA").param("quality", "STANDARD")
                        .param("infill", "20").param("quantity", "2").session(session).with(csrf()))
                .andExpect(redirectedUrl("/pl/print/7"));
    }

    @Test
    void formShowsMaterialsAndLimits() throws Exception {
        mvc.perform(get("/pl/print"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Wydrukujemy Twój model 3D")))
                .andExpect(content().string(containsString("PETG – wytrzymały")))
                .andExpect(content().string(containsString("256 × 256 × 256 mm")))
                .andExpect(content().string(containsString("enctype=\"multipart/form-data\"")));
    }

    @Test
    void quotePageShowsPriceModelDataAndShipping() throws Exception {
        uploadQuote();

        mvc.perform(get("/pl/print/7").session(session))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("79,16 zł")))
                .andExpect(content().string(containsString("39,58 zł za sztukę")))
                .andExpect(content().string(containsString("50,0 × 50,0 × 50,0 mm")))
                .andExpect(content().string(containsString("5 h 53 min")))
                .andExpect(content().string(containsString("Paczkomat InPost")))
                .andExpect(content().string(containsString("94,15 zł")))
                .andExpect(content().string(containsString("za ok. 2 dni robocze")))
                .andExpect(content().string(containsString("Porównaj materiały")))
                .andExpect(content().string(containsString("81,20 zł")))
                .andExpect(content().string(containsString("data-scale-range")))
                .andExpect(content().string(not(containsString("tajny-token"))));
        mvc.perform(get("/en/print/7").session(session))
                .andExpect(content().string(containsString("PLN 79.16")))
                .andExpect(content().string(containsString("Price for 2 pieces")))
                .andExpect(content().string(containsString("50.0 × 50.0 × 50.0 mm")))
                .andExpect(content().string(containsString("~68.2 g")));
    }

    @Test
    void bambuProjectShowsPlatesAndSendsChosenPlate() throws Exception {
        List<Plate> plates = List.of(
                new Plate(1, "Obudowa", 2, new BigDecimal("2.00"), 60, 10, 10, true),
                new Plate(2, null, 1, new BigDecimal("8.00"), 20, 20, 20, false));
        QuoteView project = new QuoteView(7L, null, "projekt.3mf", new BigDecimal("8.00"), 20, 20, 20, "PLA",
                "STANDARD", 20, 1, null, 100, 1, QUOTE.quote(), QUOTE.shipping(), QUOTE.alternatives(), 2, plates);
        when(client.quote(7L, "tajny-token")).thenReturn(project);
        when(client.requote(eq(7L), eq("tajny-token"), any(QuoteOptions.class))).thenReturn(project);
        uploadQuote();

        mvc.perform(get("/pl/print/7").session(session))
                .andExpect(content().string(containsString("Co wydrukować?")))
                .andExpect(content().string(containsString("Wszystkie płyty (2)")))
                .andExpect(content().string(containsString("Płyta 1: Obudowa")))
                .andExpect(content().string(containsString("2 części · 60,0 × 10,0 × 10,0 mm")))
                .andExpect(content().string(containsString("1 część · 20,0 × 20,0 × 20,0 mm")))
                .andExpect(content().string(containsString("value=\"2\" checked")))
                .andExpect(content().string(containsString("src=\"/pl/print/7/plates/1.png\"")))
                .andExpect(content().string(not(containsString("/pl/print/7/plates/2.png"))));

        byte[] png = {(byte) 0x89, 'P', 'N', 'G', 1, 2, 3};
        when(client.plateThumbnail(7L, "tajny-token", 1)).thenReturn(png);
        mvc.perform(get("/pl/print/7/plates/1.png").session(session))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Type", "image/png"))
                .andExpect(header().string("X-Content-Type-Options", "nosniff"))
                .andExpect(content().bytes(png));
        mvc.perform(get("/pl/print/7/plates/1.png")).andExpect(status().isNotFound());
        when(client.plateThumbnail(7L, "tajny-token", 2)).thenThrow(new QuoteNotFoundException());
        mvc.perform(get("/pl/print/7/plates/2.png").session(session)).andExpect(status().isNotFound());
        mvc.perform(get("/en/print/7").session(session))
                .andExpect(content().string(containsString("Plate 2")))
                .andExpect(content().string(containsString("1 part · 20.0 × 20.0 × 20.0 mm")));

        mvc.perform(post("/pl/print/7/requote").session(session).with(csrf()).accept(MediaType.APPLICATION_JSON)
                        .param("material", "PLA").param("quality", "STANDARD").param("infill", "20")
                        .param("quantity", "1").param("plate", "1"))
                .andExpect(jsonPath("$.parts").value("1"));
        verify(client).requote(7L, "tajny-token", new QuoteOptions("PLA", "STANDARD", 20, 1, null, 100, 1));
        mvc.perform(post("/pl/print/7/requote").session(session).with(csrf())
                        .param("material", "PLA").param("quality", "STANDARD").param("infill", "20")
                        .param("quantity", "1").param("plate", ""))
                .andExpect(redirectedUrl("/pl/print/7"));
        verify(client).requote(7L, "tajny-token", new QuoteOptions("PLA", "STANDARD", 20, 1, null, 100, null));
        mvc.perform(post("/pl/print/7/requote").session(session).with(csrf()).accept(MediaType.APPLICATION_JSON)
                        .param("material", "PLA").param("plate", "99"))
                .andExpect(status().isUnprocessableEntity());
    }

    @Test
    void otherVisitorCannotOpenSomeoneElsesQuote() throws Exception {
        uploadQuote();

        mvc.perform(get("/pl/print/7"))
                .andExpect(redirectedUrl("/pl/print"))
                .andExpect(flash().attribute("problem", containsString("wygasła")));
    }

    @Test
    void onlyStlFilesAreSent() throws Exception {
        mvc.perform(multipart("/pl/print").file(stl("smok.exe")).param("material", "PLA").with(csrf()))
                .andExpect(content().string(containsString("Przyjmujemy pliki STL i 3MF")));
        mvc.perform(multipart("/pl/print").file(stl("smok.stl")).param("material", "PLA").param("infill", "5").with(csrf()))
                .andExpect(content().string(containsString("Sprawdź opcje wydruku")));
        verify(client, never()).createQuote(anyString(), any(), any());
    }

    @Test
    void threeMfFilesAreAcceptedToo() throws Exception {
        when(client.createQuote(eq("projekt.3mf"), any(), any(QuoteOptions.class))).thenReturn(QUOTE);

        mvc.perform(multipart("/pl/print").file(stl("projekt.3mf")).param("material", "PLA").session(session).with(csrf()))
                .andExpect(redirectedUrl("/pl/print/7"));
        assertThat(PrintController.hasModelName("Model.3MF")).isTrue();
        assertThat(PrintController.hasModelName("model.obj")).isFalse();
    }

    @Test
    void liveRequoteAnswersWithFormattedJson() throws Exception {
        uploadQuote();
        QuoteView scaled = new QuoteView(7L, null, "smok.stl", new BigDecimal("15.62"), 25, 25, 25, "PETG", "STANDARD", 20, 2,
                null, 50, 1, new Quote(new BigDecimal("8.6"), new BigDecimal("0.92"), true, new BigDecimal("25.00"),
                new BigDecimal("12.50"), 2), Map.of("PARCEL_LOCKER", new BigDecimal("14.99"), "COURIER",
                new BigDecimal("19.99"), "PICKUP", BigDecimal.ZERO), Map.of("PLA", new BigDecimal("25.00"),
                "PETG", new BigDecimal("25.00")), null, null);
        when(client.requote(eq(7L), eq("tajny-token"), any(QuoteOptions.class))).thenReturn(scaled);

        mvc.perform(post("/pl/print/7/requote").session(session).with(csrf()).accept(MediaType.APPLICATION_JSON)
                        .param("material", "PETG").param("quality", "STANDARD").param("infill", "20")
                        .param("quantity", "2").param("scale", "50"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.price").value("25,00 zł"))
                .andExpect(jsonPath("$.size").value("25,0 × 25,0 × 25,0 mm"))
                .andExpect(jsonPath("$.minimumApplied").value(true))
                .andExpect(jsonPath("$.totals.PARCEL_LOCKER").value("39,99 zł"))
                .andExpect(jsonPath("$.shipping.PICKUP").value("gratis"))
                .andExpect(jsonPath("$.alternatives.PLA").value("25,00 zł"))
                .andExpect(jsonPath("$.material").value("PETG"));
        verify(client).requote(7L, "tajny-token", new QuoteOptions("PETG", "STANDARD", 20, 2, null, 50));

        mvc.perform(post("/pl/print/7/requote").session(session).with(csrf()).accept(MediaType.APPLICATION_JSON)
                        .param("material", "PETG").param("scale", "900"))
                .andExpect(status().isUnprocessableEntity())
                .andExpect(jsonPath("$.problem").value("Sprawdź opcje wydruku."));
        mvc.perform(post("/pl/print/8/requote").with(csrf()).accept(MediaType.APPLICATION_JSON).param("material", "PLA"))
                .andExpect(status().isNotFound());
    }

    @Test
    void serverRejectionIsExplained() throws Exception {
        when(client.createQuote(eq("smok.stl"), any(), any())).thenThrow(new QuoteRejectedException("Model jest większy niż stół"));

        mvc.perform(multipart("/pl/print").file(stl("smok.stl")).param("material", "PLA").with(csrf()))
                .andExpect(content().string(containsString("Nie udało się wycenić modelu: Model jest większy niż stół")));
    }

    @Test
    void requoteSendsNewOptions() throws Exception {
        uploadQuote();

        mvc.perform(post("/pl/print/7/requote").session(session).with(csrf())
                        .param("material", "PETG").param("quality", "FINE").param("infill", "50").param("quantity", "1"))
                .andExpect(redirectedUrl("/pl/print/7"));
        verify(client).requote(7L, "tajny-token", new QuoteOptions("PETG", "FINE", 50, 1, null, 100));
    }

    @Test
    void orderNeedsDeliveryDetailsThenShowsTrackingCode() throws Exception {
        uploadQuote();
        mvc.perform(post("/pl/print/7/order").session(session).with(csrf())
                        .param("name", "Anna Nowak").param("email", "anna@example.com")
                        .param("shippingMethod", "PARCEL_LOCKER").param("consent", "true"))
                .andExpect(content().string(containsString("Podaj kod paczkomatu albo pełny adres dostawy.")));

        when(client.order(eq(7L), eq("tajny-token"), any(CustomerRequest.class)))
                .thenReturn(new OrderedPrint("D-2611-0001", "ABCD2345", new BigDecimal("79.16"),
                        new BigDecimal("14.99"), new BigDecimal("10.00"), new BigDecimal("84.15")));
        MvcResult result = mvc.perform(post("/pl/print/7/order").session(session).with(csrf())
                        .param("name", "Anna Nowak").param("email", "anna@example.com")
                        .param("shippingMethod", "PARCEL_LOCKER").param("lockerCode", "WAW01M").param("consent", "true"))
                .andExpect(redirectedUrl("/pl/print/thanks"))
                .andReturn();

        mvc.perform(get("/pl/print/thanks").session(session).flashAttrs(result.getFlashMap()))
                .andExpect(content().string(containsString("D-2611-0001")))
                .andExpect(content().string(containsString("ABCD2345")))
                .andExpect(content().string(containsString("84,15 zł")))
                .andExpect(content().string(containsString("Uwzględniliśmy rabat 10,00 zł")));
        mvc.perform(get("/pl/print/7").session(session)).andExpect(redirectedUrl("/pl/print"));
    }

    @Test
    void expiredQuoteRedirectsToUpload() throws Exception {
        uploadQuote();
        when(client.quote(7L, "tajny-token")).thenThrow(new QuoteNotFoundException());

        mvc.perform(get("/pl/print/7").session(session)).andExpect(redirectedUrl("/pl/print"));
    }

    @Test
    void trackingShowsProgressOnlyForCorrectCode() throws Exception {
        when(client.track("D-2611-0001", "ABCD2345")).thenReturn(Optional.of(new Tracking("D-2611-0001", "PRINTING",
                Instant.parse("2026-11-05T10:00:00Z"), Instant.parse("2026-11-05T12:00:00Z"), "Drukujemy jutro",
                "smok.stl", "PLA", 2, "PARCEL_LOCKER", new BigDecimal("94.15"), false, true, null)));
        when(client.track("D-2611-0002", "ABCD2345")).thenReturn(Optional.of(new Tracking("D-2611-0002", "CANCELLED",
                Instant.parse("2026-11-05T10:00:00Z"), Instant.parse("2026-11-05T12:00:00Z"), "Brak filamentu",
                "smok.stl", "PLA", 2, "PICKUP", new BigDecimal("80.00"), true, false, new BigDecimal("80.00"))));
        when(client.track("D-2611-0001", "ZLY")).thenReturn(Optional.empty());

        mvc.perform(post("/pl/track").with(csrf()).param("number", "D-2611-0001").param("code", "ABCD2345"))
                .andExpect(content().string(containsString("W druku")))
                .andExpect(content().string(containsString("Drukujemy jutro")))
                .andExpect(content().string(containsString("class=\"done\"")))
                .andExpect(content().string(containsString("Zapłać teraz")))
                .andExpect(content().string(containsString("value=\"ABCD2345\"")));
        mvc.perform(post("/pl/track").with(csrf()).param("number", "D-2611-0002").param("code", "ABCD2345"))
                .andExpect(content().string(containsString("Zwrócono 80,00 zł")))
                .andExpect(content().string(containsString("Opłacone")));
        mvc.perform(post("/pl/track").with(csrf()).param("number", "D-2611-0001").param("code", "ZLY"))
                .andExpect(content().string(containsString("Nie znaleźliśmy zlecenia")));
        mvc.perform(get("/en/track")).andExpect(content().string(containsString("Track your order")));
    }
}
