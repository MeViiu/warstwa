package pl.warstwa.desktop.ui.inventory;

import com.vaadin.browserless.BrowserlessTest;
import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.button.Button;
import com.vaadin.flow.component.notification.Notification;
import com.vaadin.flow.component.upload.Upload;
import org.junit.jupiter.api.Test;
import pl.warstwa.desktop.api.ManagementClient;
import pl.warstwa.desktop.api.dto.StaffDtos.Product;
import pl.warstwa.desktop.platform.BrowserShell;
import pl.warstwa.desktop.platform.ChosenFile;
import pl.warstwa.desktop.platform.DesktopShell;
import pl.warstwa.desktop.session.CurrentStaff;
import pl.warstwa.desktop.session.Role;
import pl.warstwa.desktop.session.StaffSession;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/** Zdjęcia produktu: w oknie programu przez systemowe okno „Otwórz”, w przeglądarce przez pole wysyłania. */
class PhotosDialogTest extends BrowserlessTest {

    private final ManagementClient client = mock(ManagementClient.class);
    private final CurrentStaff staff = mock(CurrentStaff.class);
    private final DesktopShell window = mock(DesktopShell.class);

    PhotosDialogTest() {
        when(staff.get()).thenReturn(Optional.of(new StaffSession("t", Instant.parse("2099-01-01T00:00:00Z"), "x",
                "X", Role.OWNER)));
        when(window.isNative()).thenReturn(true);
    }

    private static Product product(List<Long> images) {
        return new Product(5, "BRL-IMIE", "Brelok z imieniem", "Name keyring", new BigDecimal("12.00"),
                new BigDecimal("40"), new BigDecimal("10"), false, "IN_STOCK", "A1", "KEYRINGS", "Opis", null, "PLA",
                "czarny", true, 3, null, null, 0, false, BigDecimal.ZERO, images, null);
    }

    private static Stream<Component> all(Component root) {
        return Stream.concat(Stream.of(root), root.getChildren().flatMap(PhotosDialogTest::all));
    }

    private Button adder(PhotosDialog dialog) {
        return all(dialog).filter(Button.class::isInstance).map(Button.class::cast)
                .filter(b -> b.getText().startsWith("Dodaj zdjęcie")).findFirst().orElseThrow();
    }

    @Test
    void inTheWindowPhotoComesFromTheSystemOpenDialog() {
        when(window.openFile(anyString(), any(), anyLong()))
                .thenReturn(Optional.of(new ChosenFile("brelok.png", new byte[]{1, 2})));
        when(client.addProductImage(5, "brelok.png", new byte[]{1, 2})).thenReturn(List.of(7L));
        PhotosDialog dialog = new PhotosDialog(client, staff, product(List.of()), window);
        UI.getCurrent().add(dialog);
        dialog.open();

        assertThat(all(dialog).anyMatch(Upload.class::isInstance)).isFalse();
        test(adder(dialog)).click();

        verify(window).openFile("Wybierz zdjęcie produktu (JPG lub PNG, do 10 MB)", List.of("jpg", "jpeg", "png"),
                10L * 1024 * 1024);
        verify(client).addProductImage(5, "brelok.png", new byte[]{1, 2});
        assertThat(all(dialog).filter(c -> c.hasClassName("photo-card")).count()).isEqualTo(1);
    }

    @Test
    void cancelledOrWrongFileSendsNothing() {
        when(window.openFile(anyString(), any(), anyLong())).thenReturn(Optional.empty())
                .thenThrow(new IllegalArgumentException("Plik jest za duży: najwyżej 10 MB."));
        PhotosDialog dialog = new PhotosDialog(client, staff, product(List.of()), window);
        UI.getCurrent().add(dialog);
        dialog.open();

        test(adder(dialog)).click();
        test(adder(dialog)).click();

        verify(client, never()).addProductImage(anyLong(), anyString(), any());
        assertThat(all(UI.getCurrent()).filter(Notification.class::isInstance).map(Notification.class::cast)
                .map(n -> n.getElement().getProperty("text", "") + n.getElement().getTextRecursively()))
                .anyMatch(text -> text.contains("za duży"));
    }

    @Test
    void fullGalleryHidesTheButtonAndBrowserGetsPolishUpload() {
        PhotosDialog full = new PhotosDialog(client, staff,
                product(List.of(1L, 2L, 3L, 4L, 5L, 6L, 7L, 8L)), window);
        assertThat(adder(full).isVisible()).isFalse();

        PhotosDialog inBrowser = new PhotosDialog(client, staff, product(List.of()), new BrowserShell());
        Upload upload = all(inBrowser).filter(Upload.class::isInstance).map(Upload.class::cast).findFirst().orElseThrow();
        assertThat(upload.isVisible()).isTrue();
        assertThat(upload.getI18n().getAddFiles().getOne()).isEqualTo("Wybierz zdjęcie…");
        assertThat(PhotosDialog.polish().getError().getFileIsTooBig()).contains("10 MB");
    }
}
