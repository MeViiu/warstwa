package pl.warstwa.api.application.auth;

public class AuthenticationFailedException extends RuntimeException {

    public AuthenticationFailedException() {
        super("Nieprawidłowy login lub hasło");
    }
}
