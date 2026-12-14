package pl.warstwa.api.infrastructure.model;

import pl.warstwa.api.domain.quote.InvalidModelException;
import pl.warstwa.api.domain.quote.ModelGeometry;

import java.util.List;

/**
 * Zbiera objętość i wymiary siatki trójkąt po trójkącie, bez trzymania jej w pamięci.
 * Objętość to suma objętości czworościanów między początkiem układu a każdym trójkątem
 * (twierdzenie o dywergencji), więc działa dla każdej zamkniętej siatki, gdziekolwiek leży.
 */
final class MeshAccumulator {

    static final int MAX_TRIANGLES = 2_000_000;
    static final double MAX_COORDINATE_MM = 10_000;

    private double signedVolume;
    private double minX = Double.MAX_VALUE;
    private double minY = Double.MAX_VALUE;
    private double minZ = Double.MAX_VALUE;
    private double maxX = -Double.MAX_VALUE;
    private double maxY = -Double.MAX_VALUE;
    private double maxZ = -Double.MAX_VALUE;
    private int triangles;
    private double partVolume;
    private double volumeOfParts;
    private int parts;

    /** Trójkąt jako dziewięć współrzędnych w mm: x1 y1 z1 x2 y2 z2 x3 y3 z3. */
    void add(double[] v) {
        for (double coordinate : v) {
            if (!Double.isFinite(coordinate) || Math.abs(coordinate) > MAX_COORDINATE_MM) {
                throw new InvalidModelException("Plik modelu ma nieprawidłowe współrzędne (poza zakresem ±10 m)");
            }
        }
        if (++triangles > MAX_TRIANGLES) {
            throw new InvalidModelException("Model ma za dużo trójkątów (ponad 2 mln). Uprość siatkę przed wysłaniem.");
        }
        double volume = (v[0] * (v[4] * v[8] - v[5] * v[7])
                - v[1] * (v[3] * v[8] - v[5] * v[6])
                + v[2] * (v[3] * v[7] - v[4] * v[6])) / 6.0;
        signedVolume += volume;
        partVolume += volume;
        for (int i = 0; i < 9; i += 3) {
            minX = Math.min(minX, v[i]);
            maxX = Math.max(maxX, v[i]);
            minY = Math.min(minY, v[i + 1]);
            maxY = Math.max(maxY, v[i + 1]);
            minZ = Math.min(minZ, v[i + 2]);
            maxZ = Math.max(maxZ, v[i + 2]);
        }
    }

    /**
     * Zamyka część (jeden obiekt na stole). Objętość liczymy osobno dla każdej części, bo przy odwrotnie
     * zapisanych trójkątach jedna część mogłaby „odjąć się” od drugiej.
     */
    void endPart() {
        if (partVolume != 0) {
            volumeOfParts += Math.abs(partVolume);
            parts++;
        }
        partVolume = 0;
    }

    int triangles() {
        return triangles;
    }

    /** Kilka zamkniętych części (np. obiektów jednej płyty) jako jedna siatka. */
    static MeshAccumulator combine(List<MeshAccumulator> meshes) {
        MeshAccumulator all = new MeshAccumulator();
        for (MeshAccumulator mesh : meshes) {
            mesh.endPart();
            if (mesh.triangles == 0) {
                continue;
            }
            all.signedVolume += mesh.signedVolume;
            all.volumeOfParts += mesh.volumeOfParts;
            all.parts += mesh.parts;
            all.triangles += mesh.triangles;
            all.minX = Math.min(all.minX, mesh.minX);
            all.minY = Math.min(all.minY, mesh.minY);
            all.minZ = Math.min(all.minZ, mesh.minZ);
            all.maxX = Math.max(all.maxX, mesh.maxX);
            all.maxY = Math.max(all.maxY, mesh.maxY);
            all.maxZ = Math.max(all.maxZ, mesh.maxZ);
        }
        return all;
    }

    ModelGeometry geometry() {
        endPart();
        if (triangles == 0) {
            throw new InvalidModelException("Plik nie zawiera żadnych trójkątów");
        }
        double volume = parts > 1 ? volumeOfParts : Math.abs(signedVolume);
        return new ModelGeometry(volume, maxX - minX, maxY - minY, maxZ - minZ, triangles, Math.max(1, parts));
    }
}
