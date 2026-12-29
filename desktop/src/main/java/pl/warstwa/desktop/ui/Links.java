package pl.warstwa.desktop.ui;

import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.html.Anchor;
import com.vaadin.flow.server.streams.DownloadHandler;
import com.vaadin.flow.server.streams.DownloadResponse;

import java.io.ByteArrayInputStream;
import java.net.URI;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.function.Supplier;

/** Odnośniki do innych programów i pobieranie plików przez przeglądarkę. */
public final class Links {

    private Links() {
    }

    /** Adres e-mail klienta, który otwiera nową wiadomość w programie pocztowym. */
    public static Component email(String address) {
        if (address == null || address.isBlank()) {
            return new com.vaadin.flow.component.html.Span("–");
        }
        URI mailto = URI.create("mailto:" + URLEncoder.encode(address.trim(), StandardCharsets.UTF_8).replace("%40", "@"));
        return new Anchor(mailto.toString(), address);
    }

    /** Plik do zapisania na dysku: odnośnik, który pobiera treść z serwera dopiero po kliknięciu. */
    public static Component download(String label, Supplier<String> fileName, String mimeType, Supplier<byte[]> content) {
        Anchor anchor = new Anchor(DownloadHandler.fromInputStream(event -> {
            byte[] bytes = content.get();
            return new DownloadResponse(new ByteArrayInputStream(bytes), fileName.get(), mimeType, bytes.length);
        }), label);
        anchor.getElement().setAttribute("download", true);
        anchor.addClassName("download-link");
        return anchor;
    }
}
