package pl.warstwa.api.domain.common;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class SecretValueTest {

    @Test
    void neverPrintsItsContent() {
        assertThat(new SecretValue("12345678")).hasToString("****");
    }

    @Test
    void blankOrMissingInputGivesNoSecret() {
        assertThat(SecretValue.ofNullable(" ")).isNull();
        assertThat(SecretValue.ofNullable(null)).isNull();
    }

    @Test
    void realInputKeepsItsValue() {
        assertThat(SecretValue.ofNullable("abc").value()).isEqualTo("abc");
    }
}
