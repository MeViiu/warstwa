package pl.warstwa.api.application.inventory;

/** Zamienia przysłany plik na bezpieczne obrazy do sklepu. Odrzuca wszystko, co nie jest poprawnym zdjęciem. */
public interface ImageProcessor {

    ProcessedImage process(byte[] upload);

    /** Duże zdjęcie do galerii i miniatura do listy produktów, oba jako JPEG bez metadanych. */
    record ProcessedImage(byte[] large, byte[] thumbnail) {
    }
}
