package pl.warstwa.api.domain.common;

/** Naruszenie reguły biznesowej. Komunikat jest przeznaczony dla użytkownika. */
public abstract class DomainException extends RuntimeException {

    protected DomainException(String message) {
        super(message);
    }
}
