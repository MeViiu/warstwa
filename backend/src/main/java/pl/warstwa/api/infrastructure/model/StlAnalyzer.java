package pl.warstwa.api.infrastructure.model;

import pl.warstwa.api.domain.quote.InvalidModelException;
import pl.warstwa.api.domain.quote.ModelGeometry;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Czyta pliki STL (binarne i tekstowe). Plik nie jest nigdzie wykonywany ani zapisywany na dysku. */
public class StlAnalyzer {

    private static final int HEADER_BYTES = 80;
    private static final int TRIANGLE_BYTES = 50;
    private static final Pattern VERTEX = Pattern.compile(
            "vertex\\s+(\\S+)\\s+(\\S+)\\s+(\\S+)", Pattern.CASE_INSENSITIVE);

    public ModelGeometry analyze(byte[] file) {
        MeshAccumulator mesh = isBinary(file) ? readBinary(file) : readAscii(file);
        return mesh.geometry();
    }

    /** Binarny STL ma dokładnie 84 + 50 × (liczba trójkątów) bajtów, nawet jeśli nagłówek zaczyna się od „solid”. */
    static boolean isBinary(byte[] file) {
        if (file.length < HEADER_BYTES + 4) {
            return false;
        }
        long count = Integer.toUnsignedLong(ByteBuffer.wrap(file, HEADER_BYTES, 4).order(ByteOrder.LITTLE_ENDIAN).getInt());
        return HEADER_BYTES + 4 + count * TRIANGLE_BYTES == file.length;
    }

    private static MeshAccumulator readBinary(byte[] file) {
        ByteBuffer buffer = ByteBuffer.wrap(file).order(ByteOrder.LITTLE_ENDIAN);
        long count = Integer.toUnsignedLong(buffer.getInt(HEADER_BYTES));
        if (count > MeshAccumulator.MAX_TRIANGLES) {
            throw new InvalidModelException("Model ma za dużo trójkątów (ponad 2 mln). Uprość siatkę przed wysłaniem.");
        }
        MeshAccumulator mesh = new MeshAccumulator();
        int offset = HEADER_BYTES + 4;
        double[] v = new double[9];
        for (long t = 0; t < count; t++) {
            int vertices = offset + 12; // pomijamy wektor normalny: liczymy go sami z wierzchołków
            for (int i = 0; i < 9; i++) {
                v[i] = buffer.getFloat(vertices + i * 4);
            }
            mesh.add(v);
            offset += TRIANGLE_BYTES;
        }
        return mesh;
    }

    private static MeshAccumulator readAscii(byte[] file) {
        String text = new String(file, StandardCharsets.US_ASCII);
        if (!text.stripLeading().regionMatches(true, 0, "solid", 0, 5)) {
            throw new InvalidModelException(
                    "To nie jest plik STL ani 3MF. Wyeksportuj model do jednego z tych formatów i spróbuj ponownie.");
        }
        Matcher matcher = VERTEX.matcher(text);
        MeshAccumulator mesh = new MeshAccumulator();
        double[] v = new double[9];
        int corner = 0;
        while (matcher.find()) {
            for (int axis = 0; axis < 3; axis++) {
                v[corner * 3 + axis] = number(matcher.group(axis + 1));
            }
            corner++;
            if (corner == 3) {
                mesh.add(v);
                corner = 0;
            }
        }
        if (corner != 0) {
            throw new InvalidModelException("Plik STL jest uszkodzony: niepełny trójkąt na końcu pliku");
        }
        return mesh;
    }

    private static double number(String text) {
        try {
            return Double.parseDouble(text);
        } catch (NumberFormatException e) {
            throw new InvalidModelException("Plik STL jest uszkodzony: nieprawidłowa współrzędna");
        }
    }
}
