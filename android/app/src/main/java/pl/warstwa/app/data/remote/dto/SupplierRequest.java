package pl.warstwa.app.data.remote.dto;

public record SupplierRequest(
        String name,
        String email,
        String phone,
        String notes
) {
}