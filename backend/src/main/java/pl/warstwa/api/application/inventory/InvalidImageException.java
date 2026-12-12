package pl.warstwa.api.application.inventory;

import pl.warstwa.api.domain.common.InvalidOperationException;

/** Przysłany plik nie jest zdjęciem, które sklep może pokazać. */
public class InvalidImageException extends InvalidOperationException {

    public InvalidImageException(String message) {
        super(message);
    }
}
