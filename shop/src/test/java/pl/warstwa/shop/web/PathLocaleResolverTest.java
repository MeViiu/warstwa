package pl.warstwa.shop.web;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.mock.web.MockHttpServletRequest;

import java.util.Locale;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class PathLocaleResolverTest {

    @ParameterizedTest
    @CsvSource({
            "/en, en",
            "/en/, en",
            "/en/cart, en",
            "/pl/cart, pl",
            "/, pl",
            "/english, pl",
            "/css/shop.css, pl"
    })
    void languageComesFromFirstPathSegment(String path, String language) {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", path);

        assertThat(new PathLocaleResolver().resolveLocale(request).getLanguage()).isEqualTo(language);
    }

    @ParameterizedTest
    @CsvSource({
            "/pl/cart, en, /en/cart",
            "/en/p/BRL-LOGO, pl, /pl/p/BRL-LOGO",
            "/pl/, en, /en/",
            "/pl, en, /en/",
            "/, en, /en/"
    })
    void switchesLanguageKeepingPage(String path, String language, String expected) {
        assertThat(PathLocaleResolver.withLanguage(path, language)).isEqualTo(expected);
    }

    @Test
    void languageCannotBeChangedOutsideTheAddress() {
        assertThatThrownBy(() -> new PathLocaleResolver().setLocale(null, null, Locale.ENGLISH))
                .isInstanceOf(UnsupportedOperationException.class);
    }
}
