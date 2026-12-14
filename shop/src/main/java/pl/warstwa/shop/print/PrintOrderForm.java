package pl.warstwa.shop.print;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** Dane klienta i dostawy przy zamówieniu wydruku. Pola zależne od dostawy sprawdza {@link #deliveryComplete()}. */
public class PrintOrderForm {

    @NotBlank
    @Size(max = 120)
    private String name;

    @NotBlank
    @Email
    @Size(max = 160)
    private String email;

    @Pattern(regexp = "|[+0-9 ()-]{6,20}")
    private String phone = "";

    @Pattern(regexp = "PARCEL_LOCKER|COURIER|PICKUP")
    private String shippingMethod = "PARCEL_LOCKER";

    @Size(max = 10)
    private String lockerCode;

    @Size(max = 200)
    private String address;

    @Size(max = 1000)
    private String notes;

    @Size(max = 30)
    private String discountCode;

    @AssertTrue
    private boolean consent;

    /** Paczkomat wymaga kodu, kurier pełnego adresu. Ostateczną poprawność sprawdza jeszcze serwer. */
    @AssertTrue
    public boolean isDeliveryComplete() {
        return switch (shippingMethod == null ? "" : shippingMethod) {
            case "PARCEL_LOCKER" -> lockerCode != null && !lockerCode.isBlank();
            case "COURIER" -> address != null && address.trim().length() >= 10;
            default -> true;
        };
    }

    /** {@code language}: PL albo EN, jak wersja sklepu, w której klient zamawia. */
    public PrintModels.CustomerRequest toRequest(String language) {
        return new PrintModels.CustomerRequest(name, email, phone == null || phone.isBlank() ? null : phone,
                shippingMethod, lockerCode, address, notes,
                discountCode == null || discountCode.isBlank() ? null : discountCode.trim(), language);
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getPhone() {
        return phone;
    }

    public void setPhone(String phone) {
        this.phone = phone;
    }

    public String getShippingMethod() {
        return shippingMethod;
    }

    public void setShippingMethod(String shippingMethod) {
        this.shippingMethod = shippingMethod;
    }

    public String getLockerCode() {
        return lockerCode;
    }

    public void setLockerCode(String lockerCode) {
        this.lockerCode = lockerCode;
    }

    public String getAddress() {
        return address;
    }

    public void setAddress(String address) {
        this.address = address;
    }

    public String getNotes() {
        return notes;
    }

    public void setNotes(String notes) {
        this.notes = notes;
    }

    public String getDiscountCode() {
        return discountCode;
    }

    public void setDiscountCode(String discountCode) {
        this.discountCode = discountCode;
    }

    public boolean isConsent() {
        return consent;
    }

    public void setConsent(boolean consent) {
        this.consent = consent;
    }
}
