package pl.warstwa.desktop.ui;

import com.vaadin.browserless.BrowserlessTest;
import com.vaadin.flow.component.html.Anchor;
import com.vaadin.flow.component.html.Span;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

/** Odnośniki do poczty i pobieranie plików. */
class LinksTest extends BrowserlessTest {

    @Test
    void emailOpensNewMessage() {
        Anchor anchor = (Anchor) Links.email(" anna@example.com ");
        assertThat(anchor.getHref()).isEqualTo("mailto:anna@example.com");
    }

    @Test
    void missingEmailIsJustADash() {
        assertThat(((Span) Links.email("  ")).getText()).isEqualTo("–");
        assertThat(((Span) Links.email(null)).getText()).isEqualTo("–");
    }

    @Test
    void downloadIsMarkedAsFile() {
        Anchor anchor = (Anchor) Links.download("Pobierz plik", () -> "a.csv", "text/csv", () -> new byte[]{1});
        assertThat(anchor.getText()).isEqualTo("Pobierz plik");
        assertThat(anchor.getElement().hasAttribute("download")).isTrue();
    }
}
