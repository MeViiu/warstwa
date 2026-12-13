package pl.warstwa.api.application.purchase;

public record SupplierCommand(String name, String email, String phone, String note) {
}
