package pl.warstwa.shop.web;

import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.client.ResourceAccessException;
import pl.warstwa.shop.catalog.CatalogClient;
import pl.warstwa.shop.catalog.CatalogProduct;
import pl.warstwa.shop.catalog.ImageNotFoundException;
import pl.warstwa.shop.catalog.TestProducts;

import java.math.BigDecimal;
import java.time.Clock;
import java.util.List;
import java.util.Optional;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/** Całe strony sklepu z prawdziwymi szablonami; serwer Warstwa zastąpiony atrapą klienta API. */
@SpringBootTest(properties = "warstwa.shop.api-url=http://localhost:1")
@AutoConfigureMockMvc
class ShopIntegrationTest {

    private static final CatalogProduct KEYRING = TestProducts.simple("BRL-LOGO", "Brelok z logo", "Logo Keyring", "15.00", "IN_STOCK", 11);
    private static final CatalogProduct ORGANISER = new CatalogProduct("ORG-BIURKO", "Organizer na biurko",
            "Desk Organiser", new BigDecimal("59.00"), "MADE_TO_ORDER", 0, "ORGANIZERS",
            "Organizer z przegródkami", "Organiser with compartments", "PETG", "niebieski", true, 5,
            List.of(41L, 42L), TestProducts.NOW.minusSeconds(3600), null);

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private CatalogClient catalog;

    @MockitoBean
    private Clock clock;

    @BeforeEach
    void catalogContents() {
        when(clock.instant()).thenReturn(TestProducts.NOW);
        when(catalog.products()).thenReturn(List.of(KEYRING, ORGANISER));
        when(catalog.product("BRL-LOGO")).thenReturn(Optional.of(KEYRING));
        when(catalog.product("ORG-BIURKO")).thenReturn(Optional.of(ORGANISER));
    }

    @Test
    void rootRedirectsByBrowserLanguage() throws Exception {
        mvc.perform(get("/").header("Accept-Language", "en-GB,en;q=0.9")).andExpect(redirectedUrl("/en/"));
        mvc.perform(get("/").header("Accept-Language", "pl-PL")).andExpect(redirectedUrl("/pl/"));
    }

    @Test
    void homePageShowsCategoriesFeaturedAndNewProducts() throws Exception {
        mvc.perform(get("/pl/"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("lang=\"pl\"")))
                .andExpect(content().string(containsString("Zobacz produkty (2)")))
                .andExpect(content().string(containsString("Organizery")))
                .andExpect(content().string(containsString("href=\"/pl/catalog?category=ORGANIZERS\"")))
                .andExpect(content().string(containsString("Polecamy")))
                .andExpect(content().string(containsString("Nowość")))
                .andExpect(content().string(containsString("src=\"/img/products/41-thumb.jpg\"")))
                .andExpect(content().string(containsString("href=\"/en/\"")));

        mvc.perform(get("/en/"))
                .andExpect(content().string(containsString("lang=\"en\"")))
                .andExpect(content().string(containsString("Logo Keyring")))
                .andExpect(content().string(containsString("PLN 15.00")))
                .andExpect(content().string(containsString("Organisers")));
    }

    @Test
    void catalogInPolishAndEnglish() throws Exception {
        mvc.perform(get("/pl/catalog"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Wszystkie produkty")))
                .andExpect(content().string(containsString("2 produkty")))
                .andExpect(content().string(containsString("15,00 zł")))
                .andExpect(content().string(containsString("W magazynie: 11 szt.")));

        mvc.perform(get("/en/catalog"))
                .andExpect(content().string(containsString("All products")))
                .andExpect(content().string(containsString("Desk Organiser")))
                .andExpect(content().string(containsString("Made to order")));
    }

    @Test
    void catalogFiltersSearchesAndShowsActiveFilters() throws Exception {
        mvc.perform(get("/pl/catalog").param("availability", "order"))
                .andExpect(content().string(containsString("Organizer na biurko")))
                .andExpect(content().string(not(containsString("Brelok z logo"))))
                .andExpect(content().string(containsString("Wyczyść filtry")));
        mvc.perform(get("/en/catalog").param("q", "keyring"))
                .andExpect(content().string(containsString("Logo Keyring")))
                .andExpect(content().string(not(containsString("Desk Organiser"))))
                .andExpect(content().string(containsString("\u201ekeyring\u201d")));
        mvc.perform(get("/pl/catalog").param("category", "organizers").param("material", "PETG"))
                .andExpect(content().string(containsString("<h1>Organizery</h1>")))
                .andExpect(content().string(containsString("1 produkt")))
                .andExpect(content().string(not(containsString("Brelok z logo"))));
        mvc.perform(get("/pl/catalog").param("max", "20"))
                .andExpect(content().string(containsString("Brelok z logo")))
                .andExpect(content().string(not(containsString("Organizer na biurko</h3>"))));
    }

    @Test
    void catalogIgnoresInvalidParameters() throws Exception {
        mvc.perform(get("/pl/catalog").param("category", "<script>").param("min", "abc").param("page", "-5")
                        .param("sort", "drop table"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("2 produkty")))
                .andExpect(content().string(not(containsString("<script>"))));
    }

    @Test
    void emptyResultsOfferToClearFilters() throws Exception {
        mvc.perform(get("/pl/catalog").param("q", "nie ma takiego"))
                .andExpect(content().string(containsString("Nie znaleźliśmy produktów")))
                .andExpect(content().string(containsString("Brak produktów")));
    }

    @Test
    void productPageShowsGalleryDescriptionAndRelated() throws Exception {
        mvc.perform(get("/en/p/ORG-BIURKO"))
                .andExpect(content().string(containsString("Organiser with compartments")))
                .andExpect(content().string(containsString("src=\"/img/products/41.jpg\"")))
                .andExpect(content().string(containsString("data-large=\"/img/products/42.jpg\"")))
                .andExpect(content().string(containsString("Photo 2 of 2")))
                .andExpect(content().string(containsString("about 5 working days")))
                .andExpect(content().string(containsString("PETG")))
                .andExpect(content().string(containsString("You may also like")))
                .andExpect(content().string(containsString("Logo Keyring")));
    }

    @Test
    void productImagesAreServedFromShopWithCaching() throws Exception {
        when(catalog.image(41L, true)).thenReturn(Optional.of(new byte[]{(byte) 0xFF, (byte) 0xD8, (byte) 0xFF}));
        when(catalog.image(99L, false)).thenThrow(new ImageNotFoundException());

        mvc.perform(get("/img/products/41-thumb.jpg"))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Type", "image/jpeg"))
                .andExpect(header().string("Cache-Control", containsString("max-age=2592000")));
        mvc.perform(get("/img/products/99.jpg")).andExpect(status().isNotFound());
        mvc.perform(get("/img/products/abc.jpg")).andExpect(status().isNotFound());
    }

    @Test
    void themeFromCookieIsRenderedOnServer() throws Exception {
        mvc.perform(get("/pl/").cookie(new Cookie("theme", "dark")))
                .andExpect(content().string(containsString("data-theme=\"dark\"")));
        mvc.perform(get("/pl/").cookie(new Cookie("theme", "<script>")))
                .andExpect(content().string(not(containsString("data-theme"))));
    }

    @Test
    void securityHeadersAreSent() throws Exception {
        mvc.perform(get("/pl/"))
                .andExpect(header().string("Content-Security-Policy", containsString("script-src 'self'")))
                .andExpect(header().string("Content-Security-Policy",
                        containsString("form-action 'self' https://checkout.stripe.com;")))
                .andExpect(header().string("X-Frame-Options", "DENY"))
                .andExpect(header().string("X-Content-Type-Options", "nosniff"));
    }

    @Test
    void productPageAndMissingProduct() throws Exception {
        mvc.perform(get("/pl/p/ORG-BIURKO"))
                .andExpect(content().string(containsString("wydrukujemy specjalnie dla Ciebie")))
                .andExpect(content().string(not(containsString("class=\"add-form\""))));
        mvc.perform(get("/pl/p/NIE-MA")).andExpect(status().isNotFound())
                .andExpect(content().string(containsString("Nie ma takiego produktu")));
    }

    @Test
    void unavailableServerShowsFriendlyPage() throws Exception {
        when(catalog.products()).thenThrow(new ResourceAccessException("Connection refused"));

        mvc.perform(get("/en/catalog"))
                .andExpect(status().isServiceUnavailable())
                .andExpect(content().string(containsString("temporarily unavailable")))
                .andExpect(content().string(not(containsString("Connection refused"))));
    }
}
