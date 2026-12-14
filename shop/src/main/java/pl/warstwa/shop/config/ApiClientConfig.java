package pl.warstwa.shop.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

import java.time.Duration;

/** Jeden klient HTTP do serwera Warstwa, wspólny dla katalogu i druku na zamówienie. */
@Configuration
public class ApiClientConfig {

    @Bean
    public RestClient warstwaApi(RestClient.Builder builder, ShopProperties properties) {
        SimpleClientHttpRequestFactory requestFactory = new SimpleClientHttpRequestFactory();
        requestFactory.setConnectTimeout(Duration.ofSeconds(3));
        // Wycena dużego modelu (do 50 MB) trwa dłużej niż odczyt katalogu.
        requestFactory.setReadTimeout(Duration.ofSeconds(60));
        return builder.baseUrl(properties.apiUrl()).requestFactory(requestFactory).build();
    }
}
