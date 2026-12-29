package pl.warstwa.desktop.ui.inventory;

import com.vaadin.browserless.BrowserlessTest;
import com.vaadin.flow.component.Component;
import com.vaadin.flow.component.UI;
import com.vaadin.flow.component.upload.Upload;
import org.junit.jupiter.api.Test;
import pl.warstwa.desktop.api.ManagementClient;
import pl.warstwa.desktop.api.dto.StaffDtos.Product;
import pl.warstwa.desktop.session.CurrentStaff;
import pl.warstwa.desktop.session.Role;
import pl.warstwa.desktop.session.StaffSession;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/** Zdjęcia produktu: pole wysyłania po polsku, limit liczby zdjęć i galeria. */
class PhotosDialogTest extends BrowserlessTest {

    private final ManagementClient client = mock(ManagementClient.class);
    private final CurrentStaff staff = mock(CurrentStaff.class);

    PhotosDialogTest() {
        when(staff.get()).thenReturn(Optional.of(new StaffSession("t", Instant.parse("2099-01-01T00:00:00Z"), "x",
                "X", Role.OWNER)));
    }

    private static Product product(List<Long> images) {
        return new Product(5, "BRL-IMIE", "Brelok z imieniem", "Name keyring", new BigDecimal("12.00"),
                new BigDecimal("40"), new BigDecimal("10"), false, "IN_STOCK", "A1", "KEYRINGS", "Opis", null, "PLA",
                "czarny", true, 3, null, null, 0, false, BigDecimal.ZERO, images, null);
    }

    private static Stream<Component> all(Component root) {
        return Stream.concat(Stream.of(root), root.getChildren().flatMap(PhotosDialogTest::all));
    }

    private static Upload upload(PhotosDialog dialog) {
        return all(dialog).filter(Upload.class::isInstance).map(Upload.class::cast).findFirst().orElseThrow();
    }

    @Test
    void emptyGalleryOffersPolishUpload() {
        PhotosDialog dialog = new PhotosDialog(client, staff, product(List.of()));
        UI.getCurrent().add(dialog);
        dialog.open();

        Upload upload = upload(dialog);
        assertThat(upload.isVisible()).isTrue();
        assertThat(upload.getI18n().getAddFiles().getOne()).isEqualTo("Wybierz zdjęcie…");
        assertThat(PhotosDialog.polish().getError().getFileIsTooBig()).contains("10 MB");
    }

    @Test
    void fullGalleryShowsEveryPhotoAndHidesUpload() {
        PhotosDialog full = new PhotosDialog(client, staff, product(List.of(1L, 2L, 3L, 4L, 5L, 6L, 7L, 8L)));

        assertThat(upload(full).isVisible()).isFalse();
        assertThat(all(full).filter(c -> c.hasClassName("photo-card")).count()).isEqualTo(8);
    }
}
