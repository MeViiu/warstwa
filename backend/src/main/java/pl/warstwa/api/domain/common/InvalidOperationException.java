package pl.warstwa.api.domain.common;

public class InvalidOperationException extends DomainException {

    public InvalidOperationException(String message) {
        super(message);
    }
}
