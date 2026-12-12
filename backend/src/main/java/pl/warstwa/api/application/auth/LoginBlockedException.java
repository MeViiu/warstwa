package pl.warstwa.api.application.auth;

public class LoginBlockedException extends RuntimeException {

    public LoginBlockedException() {
        super("Zbyt wiele nieudanych prób logowania. Spróbuj ponownie za kilka minut.");
    }
}
