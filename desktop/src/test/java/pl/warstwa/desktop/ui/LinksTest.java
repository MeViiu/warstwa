package pl.warstwa.desktop.ui;

import com.vaadin.browserless.BrowserlessTest;
import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.html.Anchor;
import com.vaadin.flow.component.html.Span;
import org.junit.jupiter.api.Test;
import pl.warstwa.desktop.api.ApiProperties;
import pl.warstwa.desktop.api.WarstwaClient;
import pl.warstwa.desktop.api.dto.StaffDtos.ModelLink;
import pl.warstwa.desktop.platform.BrowserShell;
import pl.warstwa.desktop.platform.DesktopShell;
import pl.warstwa.desktop.session.CurrentStaff;

import java.net.URI;
import java.time.Instant;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** Linki i pobieranie w oknie programu (systemowe okna) i w przeglądarce (zwykłe odnośniki). */
class LinksTest extends BrowserlessTest {

    private final DesktopShell window = mock(DesktopShell.class);
    private final CurrentStaff staff = mock(CurrentStaff.class);

    LinksTest() {
        when(window.isNative()).thenReturn(true);
    }

    @Test
    void inTheWindowEmailOpensTheMailProgram() {
        Component email = Links.email(window, " anna+druk@example.com ");
        UI.getCurrent().add(email);

        assertThat(email).isInstanceOf(Button.class);
        test((Button) email).click();
        verify(window).openExternal(URI.create("mailto:anna%2Bdruk@example.com"));
        assertThat(Links.email(window, null)).isInstanceOf(Span.class);
        assertThat(Links.email(window, " ")).isInstanceOf(Span.class);
    }

    @Test
    void inTheBrowserEmailIsAPlainLink() {
        Component email = Links.email(new BrowserShell(), "anna@example.com");

        assertThat(email).isInstanceOf(Anchor.class);
        assertThat(((Anchor) email).getHref()).isEqualTo("mailto:anna@example.com");
    }

    @Test
    void inTheWindowDownloadAsksWhereToSave() {
        Component download = Links.download(window, staff, "Pobierz plik", () -> "D-1-projekt.3mf",
                "application/octet-stream", () -> new byte[]{'P', 'K'});
        UI.getCurrent().add(download);

        test((Button) download).click();

        verify(window).saveFile("D-1-projekt.3mf", new byte[]{'P', 'K'});
        Component inBrowser = Links.download(new BrowserShell(), staff, "Pobierz plik", () -> "a.csv", "text/csv",
                () -> new byte[0]);
        assertThat(inBrowser).isInstanceOf(Anchor.class);
        assertThat(inBrowser.getElement().hasAttribute("download")).isTrue();
    }

    @Test
    void bambuStudioOpensFromTheWindowWithoutTheBrowser() {
        WarstwaClient client = mock(WarstwaClient.class);
        when(client.printRequests()).thenReturn(List.of(ViewsTest.printRequest(1, "NEW", 2)));
        when(client.modelLink(1)).thenReturn(new ModelLink("/api/v1/public/model-links/abc/D-1.3mf", "D-1.3mf",
                Instant.parse("2099-01-01T00:00:00Z")));
        PrintRequestsView view = new PrintRequestsView(client, staff, new ApiProperties("http://serwer:8080", null), window);
        UI.getCurrent().add(view);

        view.openInBambu(ViewsTest.printRequest(1, "NEW", 2));

        verify(window).openExternal(URI.create("bambustudio://open?file="
                + "http%3A%2F%2Fserwer%3A8080%2Fapi%2Fv1%2Fpublic%2Fmodel-links%2Fabc%2FD-1.3mf"));
        verify(window, never()).saveFile(anyString(), any());
    }

    @Test
    void browserShellRefusesWindowOnlyActions() {
        BrowserShell browser = new BrowserShell();
        assertThat(browser.isNative()).isFalse();
        assertThatThrownBy(() -> browser.openExternal(URI.create("mailto:a@b.pl")))
                .isInstanceOf(UnsupportedOperationException.class);
        assertThatThrownBy(() -> browser.saveFile("a", new byte[0])).isInstanceOf(UnsupportedOperationException.class);
    }
}
