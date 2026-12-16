package pl.warstwa.app.data.remote.dto;

public record SupplierDto(
        long id,
        String name,
        String email,
        String phone,
        String notes
) {
}