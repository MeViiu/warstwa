package pl.warstwa.api.infrastructure.crypto;

import jakarta.persistence.AttributeConverter;
import jakarta.persistence.Converter;
import pl.warstwa.api.domain.common.SecretValue;

/** Każde pole typu {@link SecretValue} trafia do bazy zaszyfrowane AES-GCM. */
@Converter(autoApply = true)
public class SecretValueConverter implements AttributeConverter<SecretValue, String> {

    private final AesGcmEncryptor encryptor;

    public SecretValueConverter(AesGcmEncryptor encryptor) {
        this.encryptor = encryptor;
    }

    @Override
    public String convertToDatabaseColumn(SecretValue secret) {
        return secret == null ? null : encryptor.encrypt(secret.value());
    }

    @Override
    public SecretValue convertToEntityAttribute(String encrypted) {
        return encrypted == null ? null : new SecretValue(encryptor.decrypt(encrypted));
    }
}
