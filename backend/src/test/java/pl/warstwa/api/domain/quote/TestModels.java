package pl.warstwa.api.domain.quote;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

/** Sześcian jako plik STL (binarny i tekstowy) i 3MF do testów wyceny. */
public final class TestModels {

    /** 12 trójkątów sześcianu o boku 1, zorientowanych na zewnątrz. */
    private static final double[][] CUBE = {
            {0, 0, 0, 0, 1, 0, 1, 1, 0}, {0, 0, 0, 1, 1, 0, 1, 0, 0},
            {0, 0, 1, 1, 0, 1, 1, 1, 1}, {0, 0, 1, 1, 1, 1, 0, 1, 1},
            {0, 0, 0, 1, 0, 0, 1, 0, 1}, {0, 0, 0, 1, 0, 1, 0, 0, 1},
            {0, 1, 0, 0, 1, 1, 1, 1, 1}, {0, 1, 0, 1, 1, 1, 1, 1, 0},
            {0, 0, 0, 0, 0, 1, 0, 1, 1}, {0, 0, 0, 0, 1, 1, 0, 1, 0},
            {1, 0, 0, 1, 1, 0, 1, 1, 1}, {1, 0, 0, 1, 1, 1, 1, 0, 1}};

    private TestModels() {
    }

    public static byte[] binaryCube(double sideMm) {
        ByteBuffer buffer = ByteBuffer.allocate(84 + CUBE.length * 50).order(ByteOrder.LITTLE_ENDIAN);
        buffer.put(new byte[80]);
        buffer.putInt(CUBE.length);
        for (double[] triangle : CUBE) {
            buffer.putFloat(0).putFloat(0).putFloat(0);
            for (double coordinate : triangle) {
                buffer.putFloat((float) (coordinate * sideMm + 100));
            }
            buffer.putShort((short) 0);
        }
        return buffer.array();
    }

    public static byte[] asciiCube(double sideMm) {
        StringBuilder text = new StringBuilder("solid cube\n");
        for (double[] triangle : CUBE) {
            text.append(" facet normal 0 0 0\n  outer loop\n");
            for (int i = 0; i < 9; i += 3) {
                text.append("   vertex ").append(triangle[i] * sideMm).append(' ')
                        .append(triangle[i + 1] * sideMm).append(' ').append(triangle[i + 2] * sideMm).append('\n');
            }
            text.append("  endloop\n endfacet\n");
        }
        return text.append("endsolid cube\n").toString().getBytes(StandardCharsets.US_ASCII);
    }

    public static ModelGeometry cube(double sideMm) {
        return new ModelGeometry(sideMm * sideMm * sideMm, sideMm, sideMm, sideMm, 12);
    }

    /** Sześcian o boku 1 jako obiekt 3MF (8 wierzchołków, 12 trójkątów). */
    public static String cubeObject(String id) {
        return "<object id=\"" + id + "\" type=\"model\"><mesh><vertices>"
                + "<vertex x=\"0\" y=\"0\" z=\"0\"/><vertex x=\"1\" y=\"0\" z=\"0\"/><vertex x=\"1\" y=\"1\" z=\"0\"/>"
                + "<vertex x=\"0\" y=\"1\" z=\"0\"/><vertex x=\"0\" y=\"0\" z=\"1\"/><vertex x=\"1\" y=\"0\" z=\"1\"/>"
                + "<vertex x=\"1\" y=\"1\" z=\"1\"/><vertex x=\"0\" y=\"1\" z=\"1\"/></vertices><triangles>"
                + "<triangle v1=\"0\" v2=\"2\" v3=\"1\"/><triangle v1=\"0\" v2=\"3\" v3=\"2\"/>"
                + "<triangle v1=\"4\" v2=\"5\" v3=\"6\"/><triangle v1=\"4\" v2=\"6\" v3=\"7\"/>"
                + "<triangle v1=\"0\" v2=\"1\" v3=\"5\"/><triangle v1=\"0\" v2=\"5\" v3=\"4\"/>"
                + "<triangle v1=\"3\" v2=\"7\" v3=\"6\"/><triangle v1=\"3\" v2=\"6\" v3=\"2\"/>"
                + "<triangle v1=\"0\" v2=\"4\" v3=\"7\"/><triangle v1=\"0\" v2=\"7\" v3=\"3\"/>"
                + "<triangle v1=\"1\" v2=\"2\" v3=\"6\"/><triangle v1=\"1\" v2=\"6\" v3=\"5\"/>"
                + "</triangles></mesh></object>";
    }

    public static String model3mf(String unit, String objects, String build) {
        return "<?xml version=\"1.0\" encoding=\"UTF-8\"?><model unit=\"" + unit + "\" "
                + "xmlns=\"http://schemas.microsoft.com/3dmanufacturing/core/2015/02\" "
                + "xmlns:p=\"http://schemas.microsoft.com/3dmanufacturing/production/2015/06\">"
                + "<resources>" + objects + "</resources><build>" + build + "</build></model>";
    }

    /** Archiwum z tekstów (XML) albo bajtów (obrazki). */
    public static byte[] zip(Map<String, ?> entries) throws IOException {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (ZipOutputStream zip = new ZipOutputStream(bytes)) {
            for (Map.Entry<String, ?> entry : entries.entrySet()) {
                zip.putNextEntry(new ZipEntry(entry.getKey()));
                zip.write(entry.getValue() instanceof byte[] raw ? raw
                        : String.valueOf(entry.getValue()).getBytes(StandardCharsets.UTF_8));
                zip.closeEntry();
            }
        }
        return bytes.toByteArray();
    }

    /** Obrazek PNG o podanych wymiarach (półprzezroczysty, jak podglądy z Bambu Studio). */
    public static byte[] png(int width, int height) throws IOException {
        java.awt.image.BufferedImage image = new java.awt.image.BufferedImage(width, height,
                java.awt.image.BufferedImage.TYPE_INT_ARGB);
        java.awt.Graphics2D g = image.createGraphics();
        g.setColor(new java.awt.Color(232, 93, 31, 200));
        g.fillOval(width / 4, height / 4, width / 2, height / 2);
        g.dispose();
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        javax.imageio.ImageIO.write(image, "png", bytes);
        return bytes.toByteArray();
    }

    /** Projekt z płytami jak {@link #bambuPlates()}, z podglądem płyty 1 (płyta 2 go nie ma). */
    public static byte[] bambuPlatesWithThumbnail() throws IOException {
        Map<String, Object> entries = new LinkedHashMap<>();
        try (java.util.zip.ZipInputStream in = new java.util.zip.ZipInputStream(
                new java.io.ByteArrayInputStream(bambuPlates()))) {
            ZipEntry entry;
            while ((entry = in.getNextEntry()) != null) {
                entries.put(entry.getName(), in.readAllBytes());
            }
        }
        entries.put("Metadata/plate_1.png", png(512, 512));
        entries.put("Metadata/plate_1_small.png", png(128, 128));
        return zip(entries);
    }

    public static byte[] simple3mf(String unit, String objects, String build) throws IOException {
        Map<String, String> entries = new LinkedHashMap<>();
        entries.put("[Content_Types].xml", "<Types/>");
        entries.put("_rels/.rels", "<Relationships><Relationship Target=\"/3D/3dmodel.model\" Id=\"r0\" "
                + "Type=\"http://schemas.microsoft.com/3dmanufacturing/2013/01/3dmodel\"/></Relationships>");
        entries.put("3D/3dmodel.model", model3mf(unit, objects, build));
        return zip(entries);
    }


    /**
     * Projekt Bambu Studio z płytami: na płycie 1 („Obudowa”) dwie kopie sześcianu 10 mm, na płycie 2
     * sześcian 20 mm, płyta 3 jest pusta. Płyty leżą obok siebie, jak w Bambu Studio.
     */
    public static byte[] bambuPlates() throws IOException {
        Map<String, String> entries = new LinkedHashMap<>();
        entries.put("_rels/.rels", "<Relationships><Relationship Target=\"/3D/3dmodel.model\" Id=\"r0\" "
                + "Type=\"http://schemas.microsoft.com/3dmanufacturing/2013/01/3dmodel\"/></Relationships>");
        entries.put("3D/3dmodel.model", model3mf("millimeter", cubeObject("1") + cubeObject("2"),
                "<item objectid=\"1\" transform=\"10 0 0 0 10 0 0 0 10 0 0 0\"/>"
                        + "<item objectid=\"1\" transform=\"10 0 0 0 10 0 0 0 10 50 0 0\"/>"
                        + "<item objectid=\"2\" transform=\"20 0 0 0 20 0 0 0 20 300 0 0\"/>"));
        entries.put("Metadata/model_settings.config", "<?xml version=\"1.0\" encoding=\"UTF-8\"?><config>"
                + "<object id=\"1\"><metadata key=\"name\" value=\"kostka\"/></object>"
                + plate(1, "Obudowa <b>", "<model_instance><metadata key=\"object_id\" value=\"1\"/>"
                + "<metadata key=\"instance_id\" value=\"0\"/></model_instance>"
                + "<model_instance><metadata key=\"object_id\" value=\"1\"/>"
                + "<metadata key=\"instance_id\" value=\"1\"/></model_instance>")
                + plate(2, "", "<model_instance><metadata key=\"object_id\" value=\"2\"/>"
                + "<metadata key=\"instance_id\" value=\"0\"/></model_instance>")
                + plate(3, "Pusta", "")
                + "</config>");
        return zip(entries);
    }

    private static String plate(int number, String name, String instances) {
        return "<plate><metadata key=\"plater_id\" value=\"" + number + "\"/>"
                + "<metadata key=\"plater_name\" value=\"" + name.replace("<", "&lt;").replace(">", "&gt;") + "\"/>"
                + instances + "</plate>";
    }
}
