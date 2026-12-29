package pl.warstwa.desktop.api;

/** Token logowania wygasł albo został odrzucony: pracownik musi zalogować się ponownie. */
public class SessionExpiredException extends ApiException {

    public SessionExpiredException() {
        super(401, "Sesja wygasła. Zaloguj się ponownie.");
    }
}
