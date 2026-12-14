package pl.warstwa.api.infrastructure.model;

import org.junit.jupiter.api.Test;
import pl.warstwa.api.domain.quote.InvalidModelException;
import pl.warstwa.api.domain.quote.ModelGeometry;
import pl.warstwa.api.domain.quote.TestModels;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.within;

class StlAnalyzerTest {

    private final ModelFileAnalyzer analyzer = new ModelFileAnalyzer();

    @Test
    void binaryCubeHasItsVolumeAndSizeWherever_itLies() {
        ModelGeometry geometry = analyzer.analyze(TestModels.binaryCube(20)).whole();

        assertThat(geometry.volumeMm3()).isCloseTo(8000, within(0.5));
        assertThat(geometry.sizeX()).isCloseTo(20, within(0.001));
        assertThat(geometry.sizeZ()).isCloseTo(20, within(0.001));
        assertThat(geometry.triangles()).isEqualTo(12);
        assertThat(geometry.volumeCm3()).isEqualByComparingTo("8.00");
    }

    @Test
    void asciiStlIsReadToo() {
        ModelGeometry geometry = analyzer.analyze(TestModels.asciiCube(10)).whole();

        assertThat(geometry.volumeMm3()).isCloseTo(1000, within(0.01));
        assertThat(StlAnalyzer.isBinary(TestModels.asciiCube(10))).isFalse();
        assertThat(StlAnalyzer.isBinary(TestModels.binaryCube(10))).isTrue();
    }

    @Test
    void otherFilesAreRejected() {
        assertThatThrownBy(() -> analyzer.analyze("<html>nie model</html>".getBytes(StandardCharsets.UTF_8)))
                .isInstanceOf(InvalidModelException.class).hasMessageContaining("STL");
        assertThatThrownBy(() -> analyzer.analyze(new byte[0])).hasMessageContaining("pusty");
        assertThatThrownBy(() -> analyzer.analyze("solid x\nendsolid x".getBytes(StandardCharsets.US_ASCII)))
                .hasMessageContaining("trójkątów");
        assertThatThrownBy(() -> analyzer.analyze("solid x\n vertex 1 2 3\n vertex 1 2".getBytes(StandardCharsets.US_ASCII)))
                .isInstanceOf(InvalidModelException.class);
        assertThatThrownBy(() -> analyzer.analyze("solid x\n vertex a b c\n".getBytes(StandardCharsets.US_ASCII)))
                .hasMessageContaining("współrzędna");
    }

    @Test
    void absurdCoordinatesAndFlatMeshesAreRejected() {
        byte[] huge = TestModels.binaryCube(20);
        ByteBuffer.wrap(huge).order(ByteOrder.LITTLE_ENDIAN).putFloat(84 + 12, Float.NaN);
        assertThatThrownBy(() -> analyzer.analyze(huge)).hasMessageContaining("współrzędne");

        String flat = "solid f\n vertex 0 0 0\n vertex 1 0 0\n vertex 0 1 0\nendsolid f";
        assertThatThrownBy(() -> analyzer.analyze(flat.getBytes(StandardCharsets.US_ASCII)))
                .hasMessageContaining("objętości");
    }

    @Test
    void declaredTriangleCountMustMatchFileSize() {
        byte[] lying = TestModels.binaryCube(20);
        ByteBuffer.wrap(lying).order(ByteOrder.LITTLE_ENDIAN).putInt(80, 5_000_000);

        assertThat(StlAnalyzer.isBinary(lying)).isFalse();
        assertThatThrownBy(() -> analyzer.analyze(lying)).isInstanceOf(InvalidModelException.class);
    }
}
