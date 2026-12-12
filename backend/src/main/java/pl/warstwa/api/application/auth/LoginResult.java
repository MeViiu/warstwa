package pl.warstwa.api.application.auth;

import pl.warstwa.api.domain.employee.Role;

import java.time.Instant;

public record LoginResult(String token, Instant expiresAt, String username, String fullName, Role role) {
}
