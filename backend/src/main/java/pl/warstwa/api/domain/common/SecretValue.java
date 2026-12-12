package pl.warstwa.api.domain.common;

/**
 * Wartość poufna (np. kod dostępu do drukarki). W bazie zapisywana zaszyfrowana,
 * a w logach i komunikatach nigdy nie pokazuje treści.
 */
public record SecretValue(String value) {

    public static SecretValue ofNullable(String value) {
        return value == null || value.isBlank() ? null : new SecretValue(value);
    }

    @Override
    public String toString() {
        return "****";
    }
}
