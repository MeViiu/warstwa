package pl.warstwa.desktop.nativeapp;

import jakarta.servlet.http.Cookie;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockFilterChain;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;
import pl.warstwa.desktop.config.LaunchTokenFilter;

import java.net.URI;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Program we własnym oknie: klucz okna, ustawienia startu i adresy przekazywane innym programom. */
class NativeAppTest {

    private static final String TOKEN = NativeSettings.newLaunchToken();

    private static MockHttpServletResponse call(MockHttpServletRequest request) throws Exception {
        MockHttpServletResponse response = new MockHttpServletResponse();
        MockFilterChain chain = new MockFilterChain();
        new LaunchTokenFilter(TOKEN).doFilter(request, response, chain);
        if (chain.getRequest() != null) {
            response.setStatus(200);
        }
        return response;
    }

    @Test
    void windowKeyBecomesCookieAndEverythingElseIsRefused() throws Exception {
        MockHttpServletRequest first = new MockHttpServletRequest("GET", "/");
        first.setParameter("launch", TOKEN);
        MockHttpServletResponse redirect = call(first);
        assertThat(redirect.getRedirectedUrl()).isEqualTo("/");
        assertThat(redirect.getHeader("Set-Cookie")).startsWith("WARSTWA_OKNO=" + TOKEN).contains("HttpOnly")
                .contains("SameSite=Strict");

        MockHttpServletRequest next = new MockHttpServletRequest("GET", "/VAADIN/build/app.js");
        next.setCookies(new Cookie("WARSTWA_OKNO", TOKEN));
        assertThat(call(next).getStatus()).isEqualTo(200);

        assertThat(call(new MockHttpServletRequest("GET", "/")).getStatus()).isEqualTo(403);
        MockHttpServletRequest wrongCookie = new MockHttpServletRequest("GET", "/");
        wrongCookie.setCookies(new Cookie("WARSTWA_OKNO", TOKEN + "x"), new Cookie("inne", "1"));
        assertThat(call(wrongCookie).getStatus()).isEqualTo(403);
        MockHttpServletRequest wrongParameter = new MockHttpServletRequest("GET", "/");
        wrongParameter.setParameter("launch", "zgadywany");
        assertThat(call(wrongParameter).getStatus()).isEqualTo(403);
        assertThatThrownBy(() -> new LaunchTokenFilter("krotki")).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new LaunchTokenFilter(null)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void settingsKeepTheInterfaceOnThisComputer() {
        assertThat(TOKEN).hasSize(43).isNotEqualTo(NativeSettings.newLaunchToken());
        Map<String, Object> settings = NativeSettings.properties(TOKEN, "C:\\Users\\Ania\\AppData\\Roaming\\Warstwa");
        assertThat(settings).containsEntry("server.address", "127.0.0.1").containsEntry("server.port", "0")
                .containsEntry("warstwa.desktop.launch-token", TOKEN)
                .containsEntry("spring.config.additional-location",
                        "optional:file:C:/Users/Ania/AppData/Roaming/Warstwa/");
        assertThat(NativeSettings.properties(TOKEN, null)).doesNotContainKey("spring.config.additional-location");
        assertThat(NativeSettings.properties(TOKEN, " ")).doesNotContainKey("spring.config.additional-location");

        String[] args = NativeSettings.arguments(new String[]{"--debug"}, Map.of("server.port", "0"));
        assertThat(args).containsExactly("--server.port=0", "--debug");
    }

    @Test
    void onlyMailBambuAndWebPagesLeaveTheWindow() {
        assertThat(ExternalLinks.allowed(URI.create("mailto:anna@example.com"))).isTrue();
        assertThat(ExternalLinks.allowed(URI.create("bambustudio://open?file=http%3A%2F%2Fx"))).isTrue();
        assertThat(ExternalLinks.allowed(URI.create("HTTPS://warstwa.pl"))).isTrue();
        assertThat(ExternalLinks.allowed(URI.create("file:///C:/Windows/system32/calc.exe"))).isFalse();
        assertThat(ExternalLinks.allowed(URI.create("javascript:alert(1)"))).isFalse();
        assertThat(ExternalLinks.allowed(URI.create("rozne"))).isFalse();
        assertThat(ExternalLinks.allowed(null)).isFalse();

        String base = "http://127.0.0.1:51000";
        assertThat(ExternalLinks.internal(base, base)).isTrue();
        assertThat(ExternalLinks.internal(base + "/zamowienia", base)).isTrue();
        assertThat(ExternalLinks.internal("http://127.0.0.1:510001/", base)).isFalse();
        assertThat(ExternalLinks.internal("mailto:a@b.pl", base)).isFalse();
        assertThat(ExternalLinks.internal(null, base)).isFalse();
        assertThat(ExternalLinks.internal(base, null)).isFalse();
    }
}
