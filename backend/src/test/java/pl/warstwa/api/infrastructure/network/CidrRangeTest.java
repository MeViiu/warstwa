package pl.warstwa.api.infrastructure.network;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class CidrRangeTest {

    private final CidrRange printers = CidrRange.parse("192.168.30.0/24");

    @ParameterizedTest
    @CsvSource({
            "192.168.30.0, true",
            "192.168.30.14, true",
            "192.168.30.255, true",
            "192.168.31.1, false",
            "10.0.0.5, false"
    })
    void checksMembership(String address, boolean expected) {
        assertThat(printers.contains(address)).isEqualTo(expected);
    }

    @ParameterizedTest
    @ValueSource(strings = {"printer.local", "192.168.30", "192.168.30.256", "192.168.30.-1", "192.168..1", "1.2.3.4.5", "192.168.30.1234"})
    void rejectsAnythingThatIsNotIpv4(String address) {
        assertThat(printers.contains(address)).isFalse();
    }

    @Test
    void rejectsNull() {
        assertThat(printers.contains(null)).isFalse();
    }

    @Test
    void wideAndExactRanges() {
        assertThat(CidrRange.parse("0.0.0.0/0").contains("8.8.8.8")).isTrue();
        assertThat(CidrRange.parse("192.168.30.14/32").contains("192.168.30.14")).isTrue();
        assertThat(CidrRange.parse("192.168.30.14/32").contains("192.168.30.15")).isFalse();
        assertThat(CidrRange.parse("192.168.0.0/16").contains("192.168.200.7")).isTrue();
        assertThat(CidrRange.parse("192.168.0.0/16").contains("192.169.0.1")).isFalse();
    }

    @ParameterizedTest
    @ValueSource(strings = {"192.168.30.0", "192.168.30.0/33", "192.168.30.0/-1", "a.b.c.d/24"})
    void rejectsInvalidDefinition(String cidr) {
        assertThatThrownBy(() -> CidrRange.parse(cidr)).isInstanceOf(IllegalArgumentException.class);
    }
}
