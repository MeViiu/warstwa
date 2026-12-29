package pl.warstwa.desktop.ui.inventory;

import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.button.ButtonVariant;
import com.vaadin.flow.component.dialog.Dialog;
import com.vaadin.flow.component.html.Div;
import com.vaadin.flow.component.html.Image;
import com.vaadin.flow.component.html.Paragraph;
import com.vaadin.flow.component.html.Span;
import com.vaadin.flow.component.icon.VaadinIcon;
import com.vaadin.flow.component.upload.Upload;
import com.vaadin.flow.component.upload.UploadI18N;
import com.vaadin.flow.server.streams.DownloadHandler;
import com.vaadin.flow.server.streams.DownloadResponse;
import com.vaadin.flow.server.streams.UploadHandler;
import pl.warstwa.desktop.api.ManagementClient;
import pl.warstwa.desktop.api.dto.StaffDtos.Product;
import pl.warstwa.desktop.platform.DesktopShell;
import pl.warstwa.desktop.session.CurrentStaff;
import pl.warstwa.desktop.ui.Feedback;
import pl.warstwa.desktop.ui.Forms;

import java.io.ByteArrayInputStream;
import java.io.UncheckedIOException;
import java.util.List;

/**
 * Zdjęcia produktu do sklepu: dodawanie z dysku (JPG/PNG do 10 MB, najwyżej 8), wybór głównego i usuwanie.
 * Serwer sprawdza każdy plik i zapisuje własną kopię bez metadanych (np. GPS).
 */
public class PhotosDialog extends Dialog {

    static final int MAX_PHOTOS = 8;
    static final int MAX_BYTES = 10 * 1024 * 1024;
    static final List<String> EXTENSIONS = List.of("jpg", "jpeg", "png");

    private final ManagementClient client;
    private final CurrentStaff staff;
    private final Product product;
    private final Div gallery = new Div();
    private final Component adder;

    public PhotosDialog(ManagementClient client, CurrentStaff staff, Product product, DesktopShell shell) {
        this.client = client;
        this.staff = staff;
        this.product = product;
        setHeaderTitle("Zdjęcia: " + product.name());
        setWidth("min(52rem, 95vw)");
        gallery.addClassName("photo-gallery");
        adder = shell.isNative() ? fromDisk(shell) : upload();
        add(new Paragraph("Pierwsze zdjęcie jest główne: pokazuje się na liście produktów w sklepie."), gallery, adder);
        getFooter().add(new Button("Zamknij", click -> close()));
        show(product.safeImageIds());
    }

    /** Okno programu: systemowe okno „Otwórz” (silnik okna nie wysyła plików z pola formularza). */
    private Button fromDisk(DesktopShell shell) {
        Button button = new Button("Dodaj zdjęcie z dysku…", VaadinIcon.UPLOAD.create(), click -> {
            try {
                shell.openFile("Wybierz zdjęcie produktu (JPG lub PNG, do 10 MB)", EXTENSIONS, MAX_BYTES)
                        .ifPresent(file -> add(file.name(), file.content()));
            } catch (IllegalArgumentException | UncheckedIOException e) {
                Feedback.error(e.getMessage());
            }
        });
        button.addThemeVariants(ButtonVariant.LUMO_PRIMARY);
        return button;
    }

    /** Przeglądarka: pole wysyłania z przeciąganiem pliku. */
    private Upload upload() {
        Upload upload = new Upload();
        upload.setUploadHandler(UploadHandler.inMemory((metadata, data) -> getUI().ifPresent(ui -> ui.access(() -> {
            upload.clearFileList();
            add(metadata.fileName(), data);
        }))));
        upload.setAcceptedMimeTypes("image/jpeg", "image/png");
        upload.setAcceptedFileExtensions(".jpg", ".jpeg", ".png");
        upload.setMaxFileSize(MAX_BYTES);
        upload.setMaxFiles(1);
        upload.setDropLabel(new Span("Upuść zdjęcie JPG lub PNG (do 10 MB)"));
        upload.addFileRejectedListener(event -> Feedback.error("Ten plik nie pasuje: zdjęcie JPG lub PNG do 10 MB."));
        upload.setI18n(polish());
        return upload;
    }

    static UploadI18N polish() {
        return new UploadI18N()
                .setAddFiles(new UploadI18N.AddFiles().setOne("Wybierz zdjęcie…").setMany("Wybierz zdjęcia…"))
                .setError(new UploadI18N.Error().setTooManyFiles("Za dużo plików naraz.")
                        .setFileIsTooBig("Plik jest za duży: najwyżej 10 MB.")
                        .setIncorrectFileType("Ten plik nie pasuje: zdjęcie JPG lub PNG."))
                .setUploading(new UploadI18N.Uploading().setError(new UploadI18N.Uploading.Error()
                        .setServerUnavailable("Nie udało się wysłać zdjęcia, spróbuj ponownie.")
                        .setUnexpectedServerError("Nie udało się wysłać zdjęcia.")
                        .setForbidden("Brak dostępu.")
                        .setFileTooLarge("Plik jest za duży: najwyżej 10 MB.")));
    }

    private void add(String fileName, byte[] data) {
        Feedback.load(staff, () -> client.addProductImage(product.id(), fileName, data)).ifPresent(this::show);
    }

    private void show(List<Long> imageIds) {
        gallery.removeAll();
        adder.setVisible(imageIds.size() < MAX_PHOTOS);
        if (imageIds.isEmpty()) {
            Paragraph none = new Paragraph("Produkt nie ma jeszcze zdjęć.");
            none.addClassName("photo-none");
            gallery.add(none);
        }
        for (int i = 0; i < imageIds.size(); i++) {
            long imageId = imageIds.get(i);
            Image image = new Image(DownloadHandler.fromInputStream(event -> {
                byte[] bytes = client.thumbnail(imageId);
                return new DownloadResponse(new ByteArrayInputStream(bytes), "zdjecie-" + imageId + ".jpg",
                        "image/jpeg", bytes.length);
            }), "Zdjęcie " + (i + 1) + " produktu " + product.name());
            Div card = new Div(image);
            card.addClassName("photo-card");
            if (i == 0) {
                Span main = new Span("Główne");
                main.getElement().getThemeList().add("badge success");
                card.add(main);
            } else {
                Button makeMain = new Button("Ustaw jako główne", click -> Feedback.load(staff,
                        () -> client.makeMainProductImage(product.id(), imageId)).ifPresent(this::show));
                makeMain.addThemeVariants(ButtonVariant.LUMO_SMALL);
                card.add(makeMain);
            }
            Button remove = new Button("Usuń", click -> Forms.confirm("Usunąć zdjęcie?",
                    "Zdjęcie zniknie ze sklepu. Tego nie da się cofnąć.", "Usuń", true,
                    () -> Feedback.load(staff, () -> client.removeProductImage(product.id(), imageId))
                            .ifPresent(this::show)));
            remove.addThemeVariants(ButtonVariant.LUMO_SMALL, ButtonVariant.LUMO_ERROR, ButtonVariant.LUMO_TERTIARY);
            card.add(remove);
            gallery.add(card);
        }
    }
}
