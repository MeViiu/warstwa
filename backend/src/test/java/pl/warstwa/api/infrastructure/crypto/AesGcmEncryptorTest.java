package pl.warstwa.api.infrastructure.crypto;

import org.junit.jupiter.api.Test;
import pl.warstwa.api.domain.common.SecretValue;

import java.util.Base64;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class AesGcmEncryptorTest {

    private static final byte[] KEY = "test-only-aes-key-32-bytes-long!".getBytes();

    private final AesGcmEncryptor encryptor = new AesGcmEncryptor(KEY);

    @Test
    void encryptsAndDecrypts() {
        String encrypted = encryptor.encrypt("kod-dostępu-123");

        assertThat(encrypted).doesNotContain("kod");
        assertThat(encryptor.decrypt(encrypted)).isEqualTo("kod-dostępu-123");
    }

    @Test
    void sameValueGivesDifferentCipherTextEachTime() {
        assertThat(encryptor.encrypt("12345678")).isNotEqualTo(encryptor.encrypt("12345678"));
    }

    @Test
    void detectsTampering() {
        byte[] data = Base64.getDecoder().decode(encryptor.encrypt("12345678"));
        data[data.length - 1] ^= 1;

        assertThatThrownBy(() -> encryptor.decrypt(Base64.getEncoder().encodeToString(data)))
                .isInstanceOf(IllegalStateException.class);
    }

    @Test
    void rejectsTooShortInput() {
        assertThatThrownBy(() -> encryptor.decrypt(Base64.getEncoder().encodeToString(new byte[12])))
                .isInstanceOf(IllegalStateException.class)
                .hasMessage("Uszkodzona zaszyfrowana wartość");
    }

    @Test
    void wrongKeyCannotDecrypt() {
        AesGcmEncryptor other = new AesGcmEncryptor("another-key-also-32-bytes-long!!".getBytes());

        assertThatThrownBy(() -> other.decrypt(encryptor.encrypt("12345678"))).isInstanceOf(IllegalStateException.class);
    }

    @Test
    void requiresExactly32ByteKey() {
        assertThatThrownBy(() -> new AesGcmEncryptor(new byte[16])).isInstanceOf(IllegalArgumentException.class);
        assertThat(AesGcmEncryptor.fromBase64Key(Base64.getEncoder().encodeToString(KEY))).isNotNull();
    }

    @Test
    void converterEncryptsSecretValues() {
        SecretValueConverter converter = new SecretValueConverter(encryptor);

        String column = converter.convertToDatabaseColumn(new SecretValue("12345678"));

        assertThat(column).isNotEqualTo("12345678");
        assertThat(converter.convertToEntityAttribute(column).value()).isEqualTo("12345678");
        assertThat(converter.convertToDatabaseColumn(null)).isNull();
        assertThat(converter.convertToEntityAttribute(null)).isNull();
    }
}
