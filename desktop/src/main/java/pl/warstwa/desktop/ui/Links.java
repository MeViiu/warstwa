package pl.warstwa.desktop.ui;

import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.html.Anchor;
import com.vaadin.flow.server.streams.DownloadHandler;
import com.vaadin.flow.server.streams.DownloadResponse;
import pl.warstwa.desktop.platform.DesktopShell;
import pl.warstwa.desktop.session.CurrentStaff;

import java.io.ByteArrayInputStream;
import java.net.URI;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.function.Supplier;

/**
 * Odnośniki do innych programów i pobieranie plików, działające tak samo w oknie programu
 * (systemowe „Zapisz jako”, poczta z systemu) i w przeglądarce (zwykłe odnośniki).
 */
public final class Links {

    private Links() {
    }

    /** Adres e-mail klienta, który otwiera nową wiadomość w programie pocztowym. */
    public static Component email(DesktopShell shell, String address) {
        if (address == null || address.isBlank()) {
            return new com.vaadin.flow.component.html.Span("–");
        }
        URI mailto = URI.create("mailto:" + URLEncoder.encode(address.trim(), StandardCharsets.UTF_8).replace("%40", "@"));
        if (!shell.isNative()) {
            return new Anchor(mailto.toString(), address);
        }
        Button button = new Button(address, click -> shell.openExternal(mailto));
        button.addThemeVariants(ButtonVariant.LUMO_TERTIARY_INLINE);
        return button;
    }

    /**
     * Plik do zapisania na dysku. W oknie programu przycisk pobiera treść z serwera i otwiera „Zapisz jako”;
     * w przeglądarce to odnośnik z pobieraniem.
     */
    public static Component download(DesktopShell shell, CurrentStaff staff, String label, Supplier<String> fileName, String mimeType,
                                     Supplier<byte[]> content) {
        if (shell.isNative()) {
            Button button = new Button(label, click -> Feedback.run(staff,
                    () -> shell.saveFile(fileName.get(), content.get())));
            button.addThemeVariants(ButtonVariant.LUMO_TERTIARY);
            return button;
        }
        Anchor anchor = new Anchor(DownloadHandler.fromInputStream(event -> {
            byte[] bytes = content.get();
            return new DownloadResponse(new ByteArrayInputStream(bytes), fileName.get(), mimeType, bytes.length);
        }), label);
        anchor.getElement().setAttribute("download", true);
        anchor.addClassName("download-link");
        return anchor;
    }
}
