package pl.warstwa.app.data.remote.dto;

import pl.warstwa.app.data.session.StaffRole;

public record EmployeeDto(
        long id,
        String username,
        String fullName,
        String role,
        boolean active
) {
    public StaffRole staffRole() {
        return StaffRole.fromName(role);
    }
}