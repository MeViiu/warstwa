package pl.warstwa.api.domain.quote;

import pl.warstwa.api.domain.common.InvalidOperationException;

/** Plik modelu nie nadaje się do wyceny (uszkodzony, pusty, za duży albo nie jest STL). */
public class InvalidModelException extends InvalidOperationException {

    public InvalidModelException(String message) {
        super(message);
    }
}
