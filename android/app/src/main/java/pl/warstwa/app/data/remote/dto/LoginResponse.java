package pl.warstwa.app.data.remote.dto;

public final class LoginResponse {

    public String token;
    public String expiresAt;
    public String username;
    public String fullName;
    public String role;

    public LoginResponse() {
    }

    public LoginResponse(String token, String expiresAt, String username, String fullName, String role) {
        this.token = token;
        this.expiresAt = expiresAt;
        this.username = username;
        this.fullName = fullName;
        this.role = role;
    }
}