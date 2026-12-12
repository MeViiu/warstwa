package pl.warstwa.api.infrastructure.crypto;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class CryptoConfig {

    @Bean
    public AesGcmEncryptor aesGcmEncryptor(CryptoProperties properties) {
        return AesGcmEncryptor.fromBase64Key(properties.key());
    }
}
