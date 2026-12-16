package pl.warstwa.app.data.remote.dto;

public record EmployeeRequest(
        String username,
        String fullName,
        String role,
        boolean active,
        String password
) {
}