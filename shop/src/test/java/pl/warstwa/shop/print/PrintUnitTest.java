package pl.warstwa.shop.print;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.context.support.ResourceBundleMessageSource;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;
import pl.warstwa.shop.catalog.Prices;
import pl.warstwa.shop.config.ShopProperties;
import pl.warstwa.shop.print.PrintModels.Plate;
import pl.warstwa.shop.print.PrintModels.Quote;
import pl.warstwa.shop.print.PrintModels.QuoteOptions;
import pl.warstwa.shop.print.PrintModels.QuoteView;
import pl.warstwa.shop.print.PrintModels.Tracking;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

/** Druk z pliku w sklepie bez serwera Warstwa: formularze, teksty wyceny, sesja i klient API. */
class PrintUnitTest {

    private static final Locale PL = Locale.forLanguageTag("pl");
    private static final Locale EN = Locale.ENGLISH;
    private static final Quote QUOTE = new Quote(new BigDecimal("68.2"), new BigDecimal("5.89"), false,
            new BigDecimal("79.16"), new BigDecimal("39.58"), 2);
    private static final Map<String, BigDecimal> SHIPPING = Map.of("PARCEL_LOCKER", new BigDecimal("14.99"),
            "COURIER", new BigDecimal("19.99"), "PICKUP", BigDecimal.ZERO);

    private static QuoteView quote(String fileName, Map<String, BigDecimal> alternatives, List<Plate> plates) {
        return new QuoteView(7L, null, fileName, new BigDecimal("1234.5"), 50, 40.26, 30, "PLA", "FINE", 30, 2, "czarny",
                150, 1, QUOTE, SHIPPING, alternatives, plates == null ? null : 1, plates);
    }

    @Test
    void quoteViewHelpers() {
        List<Plate> plates = List.of(new Plate(1, "A", 1, BigDecimal.ONE, 1, 1, 1, true),
                new Plate(2, null, 2, BigDecimal.TEN, 2, 2, 2, false));
        QuoteView view = quote("smok.3mf", Map.of("PLA", new BigDecimal("79.16"), "PETG", new BigDecimal("70.00")), plates);

        assertThat(view.fileFormat()).isEqualTo("3MF");
        assertThat(quote("model", null, null).fileFormat()).isEqualTo("STL");
        assertThat(quote(null, null, null).fileFormat()).isEqualTo("STL");
        assertThat(view.cheapestMaterial()).isEqualTo("PETG");
        assertThat(quote("a.stl", null, null).cheapestMaterial()).isNull();
        assertThat(view.shippingFor("COURIER")).isEqualByComparingTo("19.99");
        assertThat(view.totalWith("COURIER")).isEqualByComparingTo("99.15");
        assertThat(view.totalWith("NIEZNANA")).isEqualByComparingTo("79.16");
        assertThat(view.printTime()).isEqualTo("5 h 53 min");
        assertThat(view.hasPlateChoice()).isTrue();
        assertThat(view.plateCount()).isEqualTo(2);
        assertThat(quote("a.stl", null, List.of(plates.get(0))).hasPlateChoice()).isFalse();
        assertThat(quote("a.stl", null, null).hasPlateChoice()).isFalse();
        assertThat(quote("a.stl", null, null).plateCount()).isZero();
        QuoteView noShipping = new QuoteView(7L, null, "a.stl", BigDecimal.ONE, 1, 1, 1, "PLA", "STANDARD", 20, 1, null,
                100, 1, new Quote(BigDecimal.ONE, new BigDecimal("0.5"), false, BigDecimal.TEN, BigDecimal.TEN, null),
                null, null, null, null);
        assertThat(noShipping.shippingFor("COURIER")).isNull();
        assertThat(noShipping.totalWith("COURIER")).isEqualByComparingTo("10");
        assertThat(noShipping.printTime()).isEqualTo("30 min");
    }

    @Test
    void trackingSteps() {
        Tracking printing = new Tracking("D-1", "PRINTING", Instant.EPOCH, null, null, "a.stl", "PLA", 1, "PICKUP",
                BigDecimal.TEN, true, false, new BigDecimal("2.00"));
        assertThat(printing.reached("NEW")).isTrue();
        assertThat(printing.reached("PRINTING")).isTrue();
        assertThat(printing.reached("SHIPPED")).isFalse();
        assertThat(printing.hasRefund()).isTrue();
        assertThat(printing.stopped()).isFalse();
        Tracking rejected = new Tracking("D-1", "REJECTED", Instant.EPOCH, null, "Za cienkie", "a.stl", "PLA", 1,
                "PICKUP", BigDecimal.TEN, false, false, null);
        assertThat(rejected.reached("NEW")).isFalse();
        assertThat(rejected.stopped()).isTrue();
        assertThat(rejected.hasRefund()).isFalse();
        assertThat(new Tracking("D-1", "CANCELLED", null, null, null, null, null, 1, null, null, false, false,
                BigDecimal.ZERO).stopped()).isTrue();
        assertThat(new Tracking("D-1", "CANCELLED", null, null, null, null, null, 1, null, null, false, false,
                BigDecimal.ZERO).hasRefund()).isFalse();
    }

    @Test
    void quoteFormRoundTripsTheQuoteAndTrimsColour() {
        QuoteForm form = QuoteForm.of(quote("a.3mf", null, null));
        assertThat(form.getMaterial()).isEqualTo("PLA");
        assertThat(form.getQuality()).isEqualTo("FINE");
        assertThat(form.getInfill()).isEqualTo(30);
        assertThat(form.getQuantity()).isEqualTo(2);
        assertThat(form.getScale()).isEqualTo(150);
        assertThat(form.getColor()).isEqualTo("czarny");
        assertThat(form.getPlate()).isNull();
        assertThat(form.toOptions()).isEqualTo(new QuoteOptions("PLA", "FINE", 30, 2, "czarny", 150, null));

        form.setColor("  ");
        form.setPlate(2);
        form.setMaterial("PETG");
        form.setQuality("DRAFT");
        form.setInfill(15);
        form.setQuantity(4);
        form.setScale(80);
        assertThat(form.toOptions()).isEqualTo(new QuoteOptions("PETG", "DRAFT", 15, 4, null, 80, 2));
        form.setColor(" biały ");
        assertThat(form.toOptions().color()).isEqualTo("biały");
        assertThat(new QuoteOptions("PLA", "STANDARD", 20, 1, null, 100).plate()).isNull();
    }

    @Test
    void orderFormChecksDeliveryAndCleansOptionalFields() {
        PrintOrderForm form = new PrintOrderForm();
        form.setName("Anna");
        form.setEmail("anna@example.com");
        form.setConsent(true);
        assertThat(form.isConsent()).isTrue();
        assertThat(form.getShippingMethod()).isEqualTo("PARCEL_LOCKER");
        assertThat(form.isDeliveryComplete()).isFalse();
        form.setLockerCode(" ");
        assertThat(form.isDeliveryComplete()).isFalse();
        form.setLockerCode("WAW01M");
        assertThat(form.isDeliveryComplete()).isTrue();
        form.setShippingMethod("COURIER");
        form.setAddress("ul. Mała");
        assertThat(form.isDeliveryComplete()).isFalse();
        form.setAddress("ul. Długa 12, 00-001 Warszawa");
        assertThat(form.isDeliveryComplete()).isTrue();
        form.setAddress(null);
        assertThat(form.isDeliveryComplete()).isFalse();
        form.setShippingMethod("PICKUP");
        assertThat(form.isDeliveryComplete()).isTrue();
        form.setShippingMethod(null);
        assertThat(form.isDeliveryComplete()).isTrue();

        form.setShippingMethod("PICKUP");
        form.setPhone(" ");
        form.setDiscountCode("  WIOSNA10 ");
        form.setNotes("Proszę ostrożnie");
        PrintModels.CustomerRequest request = form.toRequest("EN");
        assertThat(request.phone()).isNull();
        assertThat(request.discountCode()).isEqualTo("WIOSNA10");
        assertThat(request.language()).isEqualTo("EN");
        assertThat(request.notes()).isEqualTo("Proszę ostrożnie");
        assertThat(request.name()).isEqualTo("Anna");
        form.setPhone("+48 600 100 200");
        form.setDiscountCode(null);
        assertThat(form.toRequest("PL").phone()).isEqualTo("+48 600 100 200");
        assertThat(form.toRequest("PL").discountCode()).isNull();
        form.setDiscountCode(" ");
        assertThat(form.toRequest("PL").discountCode()).isNull();
        assertThat(form.getName()).isEqualTo("Anna");
        assertThat(form.getEmail()).isEqualTo("anna@example.com");
        assertThat(form.getPhone()).isEqualTo("+48 600 100 200");
        assertThat(form.getNotes()).isEqualTo("Proszę ostrożnie");
        assertThat(form.getLockerCode()).isEqualTo("WAW01M");
        assertThat(form.getAddress()).isNull();
        assertThat(form.getDiscountCode()).isEqualTo(" ");
    }

    @Test
    void sessionKeepsOnlyTheNewestQuoteKeys() {
        PrintQuotes quotes = new PrintQuotes();
        for (long id = 1; id <= PrintQuotes.LIMIT + 2; id++) {
            quotes.remember(id, "t" + id);
        }
        assertThat(quotes.token(1)).isEmpty();
        assertThat(quotes.token(2)).isEmpty();
        assertThat(quotes.token(3)).contains("t3");
        assertThat(quotes.token(PrintQuotes.LIMIT + 2)).contains("t12");
        quotes.forget(3);
        assertThat(quotes.token(3)).isEmpty();
    }

    @Test
    void quoteTextsInBothLanguages() {
        ResourceBundleMessageSource messages = new ResourceBundleMessageSource();
        messages.setBasename("messages");
        messages.setDefaultEncoding("UTF-8");
        messages.setFallbackToSystemLocale(false);
        QuoteTexts texts = new QuoteTexts(new Prices(), messages);
        QuoteView view = quote("a.3mf", Map.of("PLA", new BigDecimal("79.16")), null);
        Plate named = new Plate(2, "Obudowa", 3, BigDecimal.ONE, 60, 20.5, 10, true);
        Plate plain = new Plate(1, " ", 1, BigDecimal.ONE, 5, 5, 5, false);

        assertThat(texts.size(view, PL)).isEqualTo("50,0 × 40,3 × 30,0 mm");
        assertThat(texts.size(view, EN)).isEqualTo("50.0 × 40.3 × 30.0 mm");
        assertThat(texts.volume(view, PL)).isEqualTo("1 234,5 cm³");
        assertThat(texts.volume(view, EN)).isEqualTo("1,234.5 cm³");
        assertThat(texts.grams(view, PL)).isEqualTo("~68,2 g");
        assertThat(texts.ready(view, PL)).isEqualTo("za ok. 2 dni robocze");
        assertThat(texts.ready(quote("a", null, null), PL)).isNotEmpty();
        assertThat(texts.plateTitle(named, PL)).isEqualTo("Płyta 2: Obudowa");
        assertThat(texts.plateTitle(plain, EN)).isEqualTo("Plate 1");
        assertThat(texts.plateDetails(named, PL)).isEqualTo("3 części · 60,0 × 20,5 × 10,0 mm");
        assertThat(texts.plateDetails(plain, EN)).isEqualTo("1 part · 5.0 × 5.0 × 5.0 mm");

        LiveQuote live = texts.live(view, PL);
        assertThat(live.price()).isEqualTo("79,16 zł");
        assertThat(live.totals()).containsEntry("COURIER", "99,15 zł");
        assertThat(live.shipping()).containsEntry("PICKUP", "gratis").containsEntry("COURIER", "19,99 zł");
        assertThat(live.alternatives()).containsEntry("PLA", "79,16 zł");
        assertThat(live.cheapest()).isEqualTo("PLA");
        assertThat(live.parts()).isEqualTo("1");
        assertThat(live.time()).isEqualTo("~5 h 53 min");
        assertThat(live.material()).isEqualTo("PLA");
        assertThat(live.minimumApplied()).isFalse();
        assertThat(texts.live(quote("a", null, null), PL).alternatives()).isEmpty();
    }

    @Test
    void clientSendsShopKeyAndQuoteTokenAndMapsErrors() {
        RestClient.Builder builder = RestClient.builder().baseUrl("http://api");
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        PrintClient client = new PrintClient(builder.build(), new ShopProperties("http://api", "klucz"), new ObjectMapper());

        server.expect(requestTo("http://api/api/v1/public/quotes/7")).andExpect(method(HttpMethod.PUT))
                .andExpect(header("X-Shop-Key", "klucz")).andExpect(header("X-Quote-Token", "t"))
                .andExpect(content().json("{\"material\":\"PLA\",\"plate\":2}"))
                .andRespond(withSuccess("{\"id\":7,\"fileName\":\"a.3mf\"}", MediaType.APPLICATION_JSON));
        server.expect(requestTo("http://api/api/v1/public/quotes/7")).andExpect(method(HttpMethod.GET))
                .andRespond(withStatus(HttpStatus.NOT_FOUND));
        server.expect(requestTo("http://api/api/v1/public/quotes/7/order")).andExpect(method(HttpMethod.POST))
                .andRespond(withStatus(HttpStatus.CONFLICT).contentType(MediaType.APPLICATION_PROBLEM_JSON)
                        .body("{\"detail\":\"Kod rabatowy wygasł\"}"));
        server.expect(requestTo("http://api/api/v1/public/quotes/7/plates/1/thumbnail"))
                .andExpect(header("X-Quote-Token", "t"))
                .andRespond(withSuccess(new byte[]{(byte) 0x89, 'P'}, MediaType.IMAGE_PNG));
        server.expect(requestTo("http://api/api/v1/public/print-requests/D-1?code=ABC"))
                .andRespond(withSuccess("{\"number\":\"D-1\",\"status\":\"NEW\",\"quantity\":1,\"paid\":false,"
                        + "\"payable\":false}", MediaType.APPLICATION_JSON));
        server.expect(requestTo("http://api/api/v1/public/print-requests/D-2?code=ZLY"))
                .andRespond(withStatus(HttpStatus.NOT_FOUND));

        assertThat(client.requote(7, "t", new QuoteOptions("PLA", "STANDARD", 20, 1, null, 100, 2)).fileName())
                .isEqualTo("a.3mf");
        assertThatThrownBy(() -> client.quote(7, "t")).isInstanceOf(QuoteNotFoundException.class);
        assertThatThrownBy(() -> client.order(7, "t", new PrintOrderForm().toRequest("PL")))
                .isInstanceOf(QuoteRejectedException.class).hasMessage("Kod rabatowy wygasł");
        assertThat(client.plateThumbnail(7, "t", 1)).startsWith((byte) 0x89);
        assertThat(client.track("D-1", "ABC")).map(Tracking::status).contains("NEW");
        assertThat(client.track("D-2", "ZLY")).isEmpty();
        server.verify();
    }

    @BeforeEach
    void plainLocale() {
        Locale.setDefault(Locale.ROOT);
    }
}
