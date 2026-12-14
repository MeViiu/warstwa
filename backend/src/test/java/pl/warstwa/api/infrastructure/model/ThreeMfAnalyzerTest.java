package pl.warstwa.api.infrastructure.model;

import org.junit.jupiter.api.Test;
import pl.warstwa.api.domain.quote.InvalidModelException;
import pl.warstwa.api.domain.quote.ModelAnalysis;
import pl.warstwa.api.domain.quote.ModelGeometry;
import pl.warstwa.api.domain.quote.ModelPlate;
import pl.warstwa.api.domain.quote.TestModels;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.within;

class ThreeMfAnalyzerTest {

    private final ModelFileAnalyzer analyzer = new ModelFileAnalyzer();

    @Test
    void scaledAndMovedCubeInCentimetres() throws IOException {
        byte[] file = TestModels.simple3mf("centimeter", TestModels.cubeObject("1"),
                "<item objectid=\"1\" transform=\"2 0 0 0 2 0 0 0 2 10 10 0\"/>");

        ModelGeometry geometry = analyzer.analyze(file).whole();

        assertThat(geometry.volumeMm3()).isCloseTo(8000, within(0.01));
        assertThat(geometry.sizeX()).isCloseTo(20, within(0.001));
        assertThat(geometry.parts()).isEqualTo(1);
        assertThat(geometry.triangles()).isEqualTo(12);
    }

    @Test
    void severalObjectsOnThePlateAreAddedUp() throws IOException {
        byte[] file = TestModels.simple3mf("millimeter", TestModels.cubeObject("1") + TestModels.cubeObject("2"),
                "<item objectid=\"1\" transform=\"10 0 0 0 10 0 0 0 10 0 0 0\"/>"
                        + "<item objectid=\"2\" transform=\"0 10 0 -10 0 0 0 0 10 50 0 0\"/>");

        ModelGeometry geometry = analyzer.analyze(file).whole();

        assertThat(geometry.volumeMm3()).isCloseTo(2000, within(0.01));
        assertThat(geometry.parts()).isEqualTo(2);
        assertThat(geometry.sizeX()).isCloseTo(50, within(0.001));
    }

    @Test
    void bambuStyleComponentsInSeparateFilesAreFollowed() throws IOException {
        Map<String, String> entries = new LinkedHashMap<>();
        entries.put("_rels/.rels", "<Relationships><Relationship Target=\"/3D/3dmodel.model\" Id=\"r0\" "
                + "Type=\"http://schemas.microsoft.com/3dmanufacturing/2013/01/3dmodel\"/></Relationships>");
        entries.put("3D/3dmodel.model", TestModels.model3mf("millimeter",
                "<object id=\"5\" type=\"model\"><components>"
                        + "<component p:path=\"/3D/Objects/object_1.model\" objectid=\"1\" transform=\"30 0 0 0 30 0 0 0 30 0 0 0\"/>"
                        + "</components></object>",
                "<item objectid=\"5\" transform=\"1 0 0 0 1 0 0 0 1 128 128 0\"/>"));
        entries.put("3D/Objects/object_1.model", TestModels.model3mf("millimeter", TestModels.cubeObject("1"), ""));
        entries.put("Metadata/plate_1.png", "x".repeat(1000));

        ModelGeometry geometry = analyzer.analyze(TestModels.zip(entries)).whole();

        assertThat(geometry.volumeMm3()).isCloseTo(27000, within(0.1));
        assertThat(geometry.sizeZ()).isCloseTo(30, within(0.001));
    }

    @Test
    void bambuPlatesAreMeasuredSeparatelyAndEmptyPlatesSkipped() throws IOException {
        ModelAnalysis analysis = analyzer.analyze(TestModels.bambuPlates());

        assertThat(analysis.plates()).extracting(ModelPlate::plateNumber).containsExactly(1, 2);
        ModelPlate first = analysis.plates().get(0);
        assertThat(first.plateName()).isEqualTo("Obudowa b");
        assertThat(first.geometry().parts()).isEqualTo(2);
        assertThat(first.geometry().volumeMm3()).isCloseTo(2000, within(0.01));
        assertThat(first.geometry().sizeX()).isCloseTo(60, within(0.001));
        assertThat(analysis.plates().get(1).plateName()).isNull();
        assertThat(analysis.plates().get(1).geometry().sizeX()).isCloseTo(20, within(0.001));
        assertThat(analysis.whole().sizeX()).isCloseTo(320, within(0.001));
        assertThat(analysis.hasPlateChoice()).isTrue();

        ModelGeometry all = analysis.geometryFor(null);
        assertThat(all.volumeMm3()).isCloseTo(10000, within(0.01));
        assertThat(all.sizeX()).isCloseTo(60, within(0.001));
        assertThat(all.sizeZ()).isCloseTo(20, within(0.001));
        assertThat(all.parts()).isEqualTo(3);
        assertThat(analysis.geometryFor(2).volumeMm3()).isCloseTo(8000, within(0.01));
    }

    @Test
    void projectWithoutPlateSettingsHasNoPlates() throws IOException {
        byte[] file = TestModels.simple3mf("millimeter", TestModels.cubeObject("1"), "<item objectid=\"1\"/>");

        ModelAnalysis analysis = analyzer.analyze(file);

        assertThat(analysis.plates()).isEmpty();
        assertThat(analysis.hasPlateChoice()).isFalse();
        assertThat(analysis.geometryFor(null)).isEqualTo(analysis.whole());
    }

    @Test
    void brokenPlateSettingsAreRejected() throws IOException {
        Map<String, String> entries = new LinkedHashMap<>();
        entries.put("3D/3dmodel.model", TestModels.model3mf("millimeter", TestModels.cubeObject("1"), "<item objectid=\"1\"/>"));
        entries.put("Metadata/model_settings.config", "<config><plate><metadata key=\"plater_id\" value=\"x\"/></plate></config>");
        assertThatThrownBy(() -> analyzer.analyze(TestModels.zip(entries))).isInstanceOf(InvalidModelException.class);

        String instance = "<model_instance><metadata key=\"object_id\" value=\"1\"/></model_instance>";
        entries.put("Metadata/model_settings.config", "<config><plate><metadata key=\"plater_id\" value=\"1\"/>"
                + instance + "</plate><plate><metadata key=\"plater_id\" value=\"1\"/>" + instance + "</plate></config>");
        assertThatThrownBy(() -> analyzer.analyze(TestModels.zip(entries))).hasMessageContaining("dwie płyty");

        StringBuilder many = new StringBuilder("<config>");
        for (int i = 1; i <= 51; i++) {
            many.append("<plate><metadata key=\"plater_id\" value=\"").append(i).append("\"/></plate>");
        }
        entries.put("Metadata/model_settings.config", many.append("</config>").toString());
        assertThatThrownBy(() -> analyzer.analyze(TestModels.zip(entries))).hasMessageContaining("za dużo płyt");
    }

    @Test
    void externalEntitiesAreNeverRead() throws IOException {
        String evil = "<?xml version=\"1.0\"?><!DOCTYPE model [<!ENTITY secret SYSTEM \"file:///etc/passwd\">]>"
                + "<model unit=\"millimeter\"><resources><object id=\"1\"><mesh><vertices>"
                + "<vertex x=\"&secret;\" y=\"0\" z=\"0\"/></vertices></mesh></object></resources>"
                + "<build><item objectid=\"1\"/></build></model>";
        Map<String, String> entries = Map.of("3D/3dmodel.model", evil);

        assertThatThrownBy(() -> analyzer.analyze(TestModels.zip(entries))).isInstanceOf(InvalidModelException.class);
    }

    @Test
    void zipBombIsStoppedAtTheLimit() throws IOException {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (ZipOutputStream zip = new ZipOutputStream(bytes)) {
            zip.putNextEntry(new ZipEntry("Metadata/bomb.bin"));
            byte[] zeros = new byte[1024 * 1024];
            for (int i = 0; i < 310; i++) {
                zip.write(zeros);
            }
            zip.closeEntry();
            zip.putNextEntry(new ZipEntry("3D/3dmodel.model"));
            zip.write(TestModels.model3mf("millimeter", TestModels.cubeObject("1"), "<item objectid=\"1\"/>").getBytes(StandardCharsets.UTF_8));
            zip.closeEntry();
        }
        assertThat(bytes.size()).isLessThan(2 * 1024 * 1024);

        assertThatThrownBy(() -> analyzer.analyze(bytes.toByteArray())).hasMessageContaining("za duży");
    }

    @Test
    void selfReferencingComponentsCannotLoopForever() throws IOException {
        byte[] file = TestModels.simple3mf("millimeter",
                "<object id=\"1\"><components><component objectid=\"1\"/></components></object>",
                "<item objectid=\"1\"/>");

        assertThatThrownBy(() -> analyzer.analyze(file)).hasMessageContaining("zagnieżdżone");
    }

    @Test
    void brokenFilesGiveClearMessages() throws IOException {
        assertThatThrownBy(() -> analyzer.analyze(TestModels.zip(Map.of("readme.txt", "hej"))))
                .hasMessageContaining("nie ma modelu");
        assertThatThrownBy(() -> analyzer.analyze(TestModels.simple3mf("lightyear", TestModels.cubeObject("1"), "<item objectid=\"1\"/>")))
                .hasMessageContaining("jednostka");
        assertThatThrownBy(() -> analyzer.analyze(TestModels.simple3mf("millimeter", TestModels.cubeObject("1"), "")))
                .hasMessageContaining("żadnego obiektu");
        assertThatThrownBy(() -> analyzer.analyze(TestModels.simple3mf("millimeter", TestModels.cubeObject("1"), "<item objectid=\"9\"/>")))
                .hasMessageContaining("brakującego obiektu");
        assertThatThrownBy(() -> analyzer.analyze(TestModels.simple3mf("millimeter", TestModels.cubeObject("1"),
                "<item objectid=\"1\" transform=\"1 2 3\"/>"))).hasMessageContaining("macierz");
        assertThatThrownBy(() -> analyzer.analyze(TestModels.simple3mf("millimeter",
                "<object id=\"1\"><mesh><vertices><vertex x=\"0\" y=\"0\" z=\"0\"/></vertices><triangles>"
                        + "<triangle v1=\"0\" v2=\"1\" v3=\"7\"/></triangles></mesh></object>", "<item objectid=\"1\"/>")))
                .hasMessageContaining("nieistniejący wierzchołek");
        byte[] notZip = {'P', 'K', 3, 4, 1, 2, 3};
        assertThatThrownBy(() -> analyzer.analyze(notZip)).isInstanceOf(InvalidModelException.class);
    }

    @Test
    void transformsCombineChildThenParent() {
        double[] scale = {2, 0, 0, 0, 2, 0, 0, 0, 2, 0, 0, 0};
        double[] move = {1, 0, 0, 0, 1, 0, 0, 0, 1, 5, 0, 0};

        assertThat(ThreeMfAnalyzer.combine(scale, move)).containsExactly(2, 0, 0, 0, 2, 0, 0, 0, 2, 5, 0, 0);
        assertThat(ThreeMfAnalyzer.combine(move, scale)).containsExactly(2, 0, 0, 0, 2, 0, 0, 0, 2, 10, 0, 0);
    }
}
