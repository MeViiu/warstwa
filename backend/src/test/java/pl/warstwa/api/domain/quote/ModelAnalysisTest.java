package pl.warstwa.api.domain.quote;

import org.junit.jupiter.api.Test;
import pl.warstwa.api.domain.common.InvalidOperationException;

import java.util.List;
import java.util.stream.IntStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ModelAnalysisTest {

    private static final ModelPlate SMALL = new ModelPlate(2, "Mała", TestModels.cube(10));
    private static final ModelPlate BIG = new ModelPlate(1, null, TestModels.cube(30));

    @Test
    void platesAreSortedAndChosenByNumber() {
        ModelAnalysis analysis = new ModelAnalysis(TestModels.cube(100), List.of(SMALL, BIG));

        assertThat(analysis.plates()).containsExactly(BIG, SMALL);
        assertThat(analysis.geometryFor(2)).isEqualTo(TestModels.cube(10));
        assertThatThrownBy(() -> analysis.geometryFor(7)).isInstanceOf(InvalidOperationException.class)
                .hasMessageContaining("nr 7");
    }

    @Test
    void allPlatesAddVolumeButNotTableSize() {
        ModelGeometry all = new ModelAnalysis(null, List.of(SMALL, BIG)).geometryFor(null);

        assertThat(all.volumeMm3()).isEqualTo(28000);
        assertThat(all.sizeX()).isEqualTo(30);
        assertThat(all.sizeY()).isEqualTo(30);
        assertThat(all.sizeZ()).isEqualTo(30);
        assertThat(all.triangles()).isEqualTo(24);
        assertThat(all.parts()).isEqualTo(2);
    }

    @Test
    void singleFileAndLimits() {
        ModelAnalysis single = ModelAnalysis.single(TestModels.cube(5));
        assertThat(single.hasPlateChoice()).isFalse();
        assertThat(single.geometryFor(null)).isEqualTo(TestModels.cube(5));
        assertThat(new ModelAnalysis(null, List.of(BIG)).hasPlateChoice()).isFalse();
        assertThat(new ModelAnalysis(null, List.of(BIG, SMALL)).hasPlateChoice()).isTrue();
        assertThatThrownBy(() -> new ModelAnalysis(null, List.of())).isInstanceOf(InvalidModelException.class);
        List<ModelPlate> tooMany = IntStream.rangeClosed(1, 51)
                .mapToObj(n -> new ModelPlate(n, null, TestModels.cube(1))).toList();
        assertThatThrownBy(() -> new ModelAnalysis(null, tooMany)).hasMessageContaining("za dużo płyt");
        assertThat(new ModelAnalysis(null, tooMany.subList(0, 50)).plates()).hasSize(50);
    }

    @Test
    void plateNamesAreCleanedForDisplay() {
        assertThat(new ModelPlate(1, "  Obudowa\u0000 <script>  #2 ", TestModels.cube(1)).plateName())
                .isEqualTo("Obudowa script #2");
        assertThat(new ModelPlate(1, " <> ", TestModels.cube(1)).plateName()).isNull();
        assertThat(new ModelPlate(1, null, TestModels.cube(1)).plateName()).isNull();
        assertThat(new ModelPlate(1, "x".repeat(80), TestModels.cube(1)).plateName()).hasSize(ModelPlate.MAX_NAME);
        assertThat(new ModelPlate(1, "x".repeat(60), TestModels.cube(1)).plateName()).hasSize(60);
        assertThatThrownBy(() -> new ModelPlate(0, null, TestModels.cube(1))).isInstanceOf(InvalidModelException.class);
        assertThat(new ModelPlate(1, null, TestModels.cube(1)).plateNumber()).isEqualTo(1);
        assertThatThrownBy(() -> new ModelPlate(1, null, null)).isInstanceOf(InvalidModelException.class);
    }
}
