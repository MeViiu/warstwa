package pl.warstwa.desktop.api;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ApiPropertiesTest {

    @Test
    void defaultsAndPublicAddress() {
        ApiProperties defaults = new ApiProperties(null, " ");
        assertThat(defaults.url()).isEqualTo("http://localhost:8080");
        assertThat(defaults.publicUrl()).isEqualTo("http://localhost:8080");

        ApiProperties lan = new ApiProperties("http://127.0.0.1:8080/", "https://pracownia.lan/");
        assertThat(lan.url()).isEqualTo("http://127.0.0.1:8080");
        assertThat(lan.publicAddress("/api/v1/public/model-links/x/a.3mf"))
                .isEqualTo("https://pracownia.lan/api/v1/public/model-links/x/a.3mf");
    }

    @Test
    void onlyHttpAddressesAndServerPaths() {
        assertThatThrownBy(() -> new ApiProperties("file:///etc/passwd", null)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new ApiProperties("http://a", "javascript:alert(1)")).isInstanceOf(IllegalArgumentException.class);
        ApiProperties api = new ApiProperties("http://a", null);
        assertThatThrownBy(() -> api.publicAddress("//zly.example/plik")).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> api.publicAddress("http://zly.example/plik")).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> api.publicAddress(null)).isInstanceOf(IllegalArgumentException.class);
    }
}
