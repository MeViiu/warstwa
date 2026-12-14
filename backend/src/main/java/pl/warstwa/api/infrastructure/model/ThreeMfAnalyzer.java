package pl.warstwa.api.infrastructure.model;

import pl.warstwa.api.domain.quote.InvalidModelException;
import pl.warstwa.api.domain.quote.ModelAnalysis;
import pl.warstwa.api.domain.quote.ModelPlate;

import javax.xml.stream.XMLInputFactory;
import javax.xml.stream.XMLStreamConstants;
import javax.xml.stream.XMLStreamException;
import javax.xml.stream.XMLStreamReader;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

/**
 * Czyta pliki 3MF (Bambu Studio, PrusaSlicer, Cura): archiwum ZIP z modelem w XML.
 * Obsługuje kilka obiektów na stole, przesunięcia i obroty (macierze transformacji), komponenty
 * w osobnych plikach (rozszerzenie „production” używane przez Bambu Studio) oraz jednostki.
 * Projekty Bambu Studio opisują w {@code Metadata/model_settings.config}, co leży na której płycie;
 * wtedy każdą płytę liczymy osobno, żeby klient mógł zamówić wydruk jednej z nich.
 * Zabezpieczenia: limit rozpakowanych danych (ochrona przed „bombą ZIP”), liczby plików w archiwum
 * i zagnieżdżenia komponentów; parser XML bez DTD i encji zewnętrznych (ochrona przed XXE).
 */
public class ThreeMfAnalyzer {

    static final long MAX_UNCOMPRESSED_BYTES = 300L * 1024 * 1024;
    static final int MAX_ENTRIES = 2000;
    static final int MAX_DEPTH = 8;
    private static final String DEFAULT_ROOT = "3d/3dmodel.model";
    private static final String PLATE_SETTINGS = "metadata/model_settings.config";
    /** Podgląd płyty zapisany przez Bambu Studio, np. {@code Metadata/plate_2.png}. */
    private static final java.util.regex.Pattern PLATE_IMAGE = java.util.regex.Pattern.compile("metadata/plate_\\d{1,3}\\.png");
    private static final double[] IDENTITY = {1, 0, 0, 0, 1, 0, 0, 0, 1, 0, 0, 0};
    private static final Map<String, Double> UNITS = Map.of(
            "micron", 0.001, "millimeter", 1.0, "centimeter", 10.0, "inch", 25.4, "foot", 304.8, "meter", 1000.0);

    static boolean isZip(byte[] file) {
        return file.length > 4 && file[0] == 'P' && file[1] == 'K' && file[2] == 3 && file[3] == 4;
    }

    public ModelAnalysis analyze(byte[] file) {
        Map<String, byte[]> parts = unzip(file);
        String rootPath = rootModel(parts);
        Map<String, ModelDocument> documents = new HashMap<>();
        ModelDocument root = document(rootPath, parts, documents);
        if (root.items.isEmpty()) {
            throw new InvalidModelException("Plik 3MF nie ma żadnego obiektu na stole");
        }
        MeshAccumulator whole = new MeshAccumulator();
        List<MeshAccumulator> itemMeshes = new ArrayList<>();
        for (Component item : root.items) {
            MeshAccumulator itemMesh = new MeshAccumulator();
            emit(item.path == null ? rootPath : item.path, item.objectId, item.transform, 0, root.unitScale, parts,
                    documents, new MeshAccumulator[]{whole, itemMesh});
            whole.endPart();
            itemMesh.endPart();
            itemMeshes.add(itemMesh);
        }
        List<PlateSpec> specs = plates(parts.get(PLATE_SETTINGS));
        List<ModelPlate> plates = plateGeometries(specs, root.items, itemMeshes);
        Map<Integer, byte[]> thumbnails = new HashMap<>();
        for (ModelPlate plate : plates) {
            PlateThumbnails.sanitize(parts.get(thumbnailPath(specs, plate.plateNumber())))
                    .ifPresent(png -> thumbnails.put(plate.plateNumber(), png));
        }
        List<ModelPlate> withThumbnails = plates.stream().map(plate -> new ModelPlate(plate.plateNumber(),
                plate.plateName(), plate.geometry(), thumbnails.containsKey(plate.plateNumber()))).toList();
        return new ModelAnalysis(whole.geometry(), withThumbnails, thumbnails);
    }

    /** Ścieżka podglądu z ustawień płyty, a gdy jej brak: nazwa, której używa Bambu Studio. */
    private static String thumbnailPath(List<PlateSpec> specs, int number) {
        return specs.stream().filter(spec -> spec.number == number && spec.thumbnail != null)
                .map(spec -> normalize(spec.thumbnail)).findFirst()
                .orElse("metadata/plate_" + number + ".png");
    }

    /** Płyta dostaje te obiekty z {@code <build>}, które Bambu Studio na niej położyło; puste płyty pomijamy. */
    private static List<ModelPlate> plateGeometries(List<PlateSpec> specs, List<Component> items,
                                                    List<MeshAccumulator> itemMeshes) {
        List<ModelPlate> plates = new ArrayList<>();
        java.util.Set<Integer> used = new java.util.HashSet<>();
        for (PlateSpec spec : specs) {
            if (!used.add(spec.number)) {
                throw new InvalidModelException("Plik 3MF ma dwie płyty o numerze " + spec.number);
            }
            List<MeshAccumulator> onPlate = new ArrayList<>();
            for (Instance instance : spec.instances) {
                int item = itemIndex(items, instance);
                if (item >= 0) {
                    onPlate.add(itemMeshes.get(item));
                }
            }
            if (!onPlate.isEmpty() && onPlate.stream().anyMatch(mesh -> mesh.triangles() > 0)) {
                plates.add(new ModelPlate(spec.number, spec.name, MeshAccumulator.combine(onPlate).geometry()));
            }
        }
        return plates;
    }

    /** Kolejne kopie tego samego obiektu to kolejne elementy {@code <item>} z tym samym numerem obiektu. */
    private static int itemIndex(List<Component> items, Instance instance) {
        int seen = 0;
        for (int i = 0; i < items.size(); i++) {
            if (items.get(i).objectId.equals(instance.objectId)) {
                if (seen == instance.instanceId) {
                    return i;
                }
                seen++;
            }
        }
        return -1;
    }

    /** Odczyt płyt z ustawień projektu Bambu Studio. Brak pliku: projekt bez płyt (np. z PrusaSlicer). */
    static List<PlateSpec> plates(byte[] settings) {
        List<PlateSpec> plates = new ArrayList<>();
        if (settings == null) {
            return plates;
        }
        PlateSpec plate = null;
        String instanceObject = null;
        Integer instanceId = null;
        boolean inInstance = false;
        try {
            XMLStreamReader reader = reader(settings);
            while (reader.hasNext()) {
                int event = reader.next();
                if (event == XMLStreamConstants.END_ELEMENT) {
                    switch (reader.getLocalName()) {
                        case "plate" -> {
                            if (plate != null && plate.number > 0) {
                                plates.add(plate);
                            }
                            plate = null;
                        }
                        case "model_instance" -> {
                            if (plate != null && instanceObject != null) {
                                plate.instances.add(new Instance(instanceObject, instanceId == null ? 0 : instanceId));
                            }
                            inInstance = false;
                        }
                        default -> {
                            // Pozostałe elementy nie zmieniają stanu odczytu.
                        }
                    }
                    continue;
                }
                if (event != XMLStreamConstants.START_ELEMENT) {
                    continue;
                }
                switch (reader.getLocalName()) {
                    case "plate" -> {
                        if (plates.size() >= ModelAnalysis.MAX_PLATES) {
                            throw new InvalidModelException("Projekt ma za dużo płyt (najwyżej " + ModelAnalysis.MAX_PLATES + ")");
                        }
                        plate = new PlateSpec();
                    }
                    case "model_instance" -> {
                        inInstance = true;
                        instanceObject = null;
                        instanceId = null;
                    }
                    case "metadata" -> {
                        if (plate == null) {
                            continue;
                        }
                        String key = attribute(reader, "key", "");
                        String value = attribute(reader, "value", "");
                        if (inInstance && "object_id".equals(key)) {
                            instanceObject = value.trim();
                        } else if (inInstance && "instance_id".equals(key)) {
                            instanceId = index(value.trim());
                        } else if (!inInstance && "plater_id".equals(key)) {
                            plate.number = index(value.trim());
                        } else if (!inInstance && "plater_name".equals(key)) {
                            plate.name = value;
                        } else if (!inInstance && "thumbnail_file".equals(key)) {
                            plate.thumbnail = value;
                        }
                    }
                    default -> {
                        // Ustawienia obiektów, filamentów itp. nie wpływają na wycenę.
                    }
                }
            }
        } catch (XMLStreamException e) {
            throw new InvalidModelException("Plik 3MF jest uszkodzony: nieprawidłowy opis płyt");
        }
        return plates;
    }

    private void emit(String path, String objectId, double[] transform, int depth, double unitScale,
                      Map<String, byte[]> parts, Map<String, ModelDocument> documents, MeshAccumulator[] meshes) {
        if (depth > MAX_DEPTH) {
            throw new InvalidModelException("Plik 3MF ma zbyt głęboko zagnieżdżone części");
        }
        ModelObject object = document(path, parts, documents).objects.get(objectId);
        if (object == null) {
            throw new InvalidModelException("Plik 3MF odwołuje się do brakującego obiektu " + objectId);
        }
        if (object.components.isEmpty()) {
            double[] corner = new double[9];
            for (int t = 0; t + 2 < object.triangles.size(); t += 3) {
                for (int c = 0; c < 3; c++) {
                    int index = object.triangles.get(t + c);
                    if (index < 0 || index * 3 + 2 >= object.vertices.size()) {
                        throw new InvalidModelException("Plik 3MF jest uszkodzony: trójkąt wskazuje nieistniejący wierzchołek");
                    }
                    apply(transform, object.vertices.get(index * 3), object.vertices.get(index * 3 + 1),
                            object.vertices.get(index * 3 + 2), unitScale, corner, c * 3);
                }
                for (MeshAccumulator mesh : meshes) {
                    mesh.add(corner);
                }
            }
            return;
        }
        for (Component component : object.components) {
            emit(component.path == null ? path : component.path, component.objectId,
                    combine(component.transform, transform), depth + 1, unitScale, parts, documents, meshes);
        }
    }

    /** Punkt jako wiersz [x y z 1] razy macierz 3MF (m00 m01 m02 m10 m11 m12 m20 m21 m22 m30 m31 m32). */
    private static void apply(double[] m, double x, double y, double z, double scale, double[] out, int offset) {
        out[offset] = (x * m[0] + y * m[3] + z * m[6] + m[9]) * scale;
        out[offset + 1] = (x * m[1] + y * m[4] + z * m[7] + m[10]) * scale;
        out[offset + 2] = (x * m[2] + y * m[5] + z * m[8] + m[11]) * scale;
    }

    /** Najpierw przekształcenie części, potem jej rodzica. */
    static double[] combine(double[] first, double[] then) {
        double[] r = new double[12];
        for (int row = 0; row < 4; row++) {
            for (int col = 0; col < 3; col++) {
                double value = row == 3 ? then[9 + col] : 0;
                for (int k = 0; k < 3; k++) {
                    value += first[row * 3 + k] * then[k * 3 + col];
                }
                r[row * 3 + col] = value;
            }
        }
        return r;
    }

    private static Map<String, byte[]> unzip(byte[] file) {
        Map<String, byte[]> parts = new HashMap<>();
        long total = 0;
        int entries = 0;
        try (ZipInputStream zip = new ZipInputStream(new ByteArrayInputStream(file))) {
            ZipEntry entry;
            byte[] buffer = new byte[64 * 1024];
            while ((entry = zip.getNextEntry()) != null) {
                if (++entries > MAX_ENTRIES) {
                    throw new InvalidModelException("Plik 3MF zawiera zbyt wiele elementów");
                }
                String name = normalize(entry.getName());
                boolean wanted = name.endsWith(".model") || name.equals("_rels/.rels") || name.equals(PLATE_SETTINGS)
                        || PLATE_IMAGE.matcher(name).matches();
                ByteArrayOutputStream content = wanted ? new ByteArrayOutputStream() : null;
                int read;
                while ((read = zip.read(buffer)) > 0) {
                    total += read;
                    if (total > MAX_UNCOMPRESSED_BYTES) {
                        throw new InvalidModelException("Plik 3MF po rozpakowaniu jest za duży (ponad 300 MB)");
                    }
                    if (content != null) {
                        content.write(buffer, 0, read);
                    }
                }
                if (content != null) {
                    parts.put(name, content.toByteArray());
                }
            }
        } catch (IOException | IllegalArgumentException e) {
            throw new InvalidModelException("Plik 3MF jest uszkodzony albo nie jest archiwum ZIP");
        }
        if (parts.keySet().stream().noneMatch(name -> name.endsWith(".model"))) {
            throw new InvalidModelException("W pliku 3MF nie ma modelu 3D");
        }
        return parts;
    }

    /** Główny model wskazuje plik _rels/.rels; gdy go brak, używamy ścieżki ze standardu. */
    private static String rootModel(Map<String, byte[]> parts) {
        byte[] rels = parts.get("_rels/.rels");
        if (rels != null) {
            try {
                XMLStreamReader reader = reader(rels);
                while (reader.hasNext()) {
                    if (reader.next() == XMLStreamConstants.START_ELEMENT
                            && "Relationship".equals(reader.getLocalName())
                            && attribute(reader, "Type", "").endsWith("/3dmodel")) {
                        String target = normalize(attribute(reader, "Target", ""));
                        if (parts.containsKey(target)) {
                            return target;
                        }
                    }
                }
            } catch (XMLStreamException e) {
                throw new InvalidModelException("Plik 3MF jest uszkodzony: nieprawidłowy opis zawartości");
            }
        }
        if (parts.containsKey(DEFAULT_ROOT)) {
            return DEFAULT_ROOT;
        }
        return parts.keySet().stream().filter(name -> name.endsWith(".model")).sorted().findFirst().orElseThrow();
    }

    private static ModelDocument document(String path, Map<String, byte[]> parts, Map<String, ModelDocument> cache) {
        ModelDocument cached = cache.get(path);
        if (cached != null) {
            return cached;
        }
        byte[] xml = parts.get(path);
        if (xml == null) {
            throw new InvalidModelException("Plik 3MF odwołuje się do brakującej części " + path);
        }
        ModelDocument parsed = parse(xml);
        cache.put(path, parsed);
        return parsed;
    }

    private static ModelDocument parse(byte[] xml) {
        ModelDocument document = new ModelDocument();
        ModelObject current = null;
        try {
            XMLStreamReader reader = reader(xml);
            while (reader.hasNext()) {
                int event = reader.next();
                if (event == XMLStreamConstants.END_ELEMENT && "object".equals(reader.getLocalName())) {
                    current = null;
                }
                if (event != XMLStreamConstants.START_ELEMENT) {
                    continue;
                }
                switch (reader.getLocalName()) {
                    case "model" -> {
                        String unit = attribute(reader, "unit", "millimeter");
                        Double scale = UNITS.get(unit);
                        if (scale == null) {
                            throw new InvalidModelException("Nieznana jednostka w pliku 3MF: " + unit);
                        }
                        document.unitScale = scale;
                    }
                    case "object" -> {
                        current = new ModelObject();
                        document.objects.put(attribute(reader, "id", ""), current);
                    }
                    case "vertex" -> {
                        if (current != null) {
                            if (current.vertices.size() / 3 >= MeshAccumulator.MAX_TRIANGLES) {
                                throw new InvalidModelException("Model ma za dużo wierzchołków. Uprość siatkę przed wysłaniem.");
                            }
                            current.vertices.add(number(attribute(reader, "x", "")));
                            current.vertices.add(number(attribute(reader, "y", "")));
                            current.vertices.add(number(attribute(reader, "z", "")));
                        }
                    }
                    case "triangle" -> {
                        if (current != null) {
                            current.triangles.add(index(attribute(reader, "v1", "")));
                            current.triangles.add(index(attribute(reader, "v2", "")));
                            current.triangles.add(index(attribute(reader, "v3", "")));
                            if (current.triangles.size() / 3 > MeshAccumulator.MAX_TRIANGLES) {
                                throw new InvalidModelException("Model ma za dużo trójkątów (ponad 2 mln). Uprość siatkę.");
                            }
                        }
                    }
                    case "component" -> {
                        if (current != null) {
                            current.components.add(component(reader));
                        }
                    }
                    case "item" -> document.items.add(component(reader));
                    default -> {
                        // Pozostałe elementy (materiały, kolory, miniatury, metadane) nie wpływają na objętość.
                    }
                }
            }
        } catch (XMLStreamException e) {
            throw new InvalidModelException("Plik 3MF jest uszkodzony: nieprawidłowy XML modelu");
        }
        return document;
    }

    private static Component component(XMLStreamReader reader) {
        String path = attribute(reader, "path", null);
        return new Component(attribute(reader, "objectid", ""), path == null ? null : normalize(path),
                transform(attribute(reader, "transform", null)));
    }

    private static double[] transform(String text) {
        if (text == null || text.isBlank()) {
            return IDENTITY;
        }
        String[] values = text.trim().split("\\s+");
        if (values.length != 12) {
            throw new InvalidModelException("Plik 3MF ma nieprawidłową macierz przekształcenia");
        }
        double[] matrix = new double[12];
        for (int i = 0; i < 12; i++) {
            matrix[i] = number(values[i]);
        }
        return matrix;
    }

    /** Parser XML bez DTD i encji: plik od klienta nie może kazać serwerowi czytać innych plików ani adresów. */
    private static XMLStreamReader reader(byte[] xml) throws XMLStreamException {
        XMLInputFactory factory = XMLInputFactory.newFactory();
        factory.setProperty(XMLInputFactory.SUPPORT_DTD, false);
        factory.setProperty(XMLInputFactory.IS_SUPPORTING_EXTERNAL_ENTITIES, false);
        factory.setProperty(XMLInputFactory.IS_REPLACING_ENTITY_REFERENCES, false);
        InputStream input = new ByteArrayInputStream(xml);
        return factory.createXMLStreamReader(input);
    }

    /** Atrybut po samej nazwie, bez względu na przestrzeń nazw (np. p:path z rozszerzenia „production”). */
    private static String attribute(XMLStreamReader reader, String name, String fallback) {
        for (int i = 0; i < reader.getAttributeCount(); i++) {
            if (name.equals(reader.getAttributeLocalName(i))) {
                return reader.getAttributeValue(i);
            }
        }
        return fallback;
    }

    private static double number(String text) {
        try {
            return Double.parseDouble(text);
        } catch (NumberFormatException e) {
            throw new InvalidModelException("Plik 3MF jest uszkodzony: nieprawidłowa liczba");
        }
    }

    private static int index(String text) {
        try {
            return Integer.parseInt(text);
        } catch (NumberFormatException e) {
            throw new InvalidModelException("Plik 3MF jest uszkodzony: nieprawidłowy numer wierzchołka");
        }
    }

    private static String normalize(String path) {
        String clean = path.replace('\\', '/');
        while (clean.startsWith("/")) {
            clean = clean.substring(1);
        }
        return clean.toLowerCase(Locale.ROOT);
    }

    private static final class ModelDocument {
        private double unitScale = 1.0;
        private final Map<String, ModelObject> objects = new HashMap<>();
        private final List<Component> items = new ArrayList<>();
    }

    private static final class ModelObject {
        private final DoubleList vertices = new DoubleList();
        private final IntList triangles = new IntList();
        private final List<Component> components = new ArrayList<>();
    }

    private record Component(String objectId, String path, double[] transform) {
    }

    /** Kopia obiektu na płycie: numer obiektu z {@code <build>} i która to jego kopia (od 0). */
    record Instance(String objectId, int instanceId) {
    }

    static final class PlateSpec {
        int number;
        String name;
        String thumbnail;
        final List<Instance> instances = new ArrayList<>();
    }

    /** Lista liczb bez opakowywania w obiekty (modele mają setki tysięcy wierzchołków). */
    private static final class DoubleList {
        private double[] values = new double[3 * 1024];
        private int size;

        void add(double value) {
            if (size == values.length) {
                values = Arrays.copyOf(values, size * 2);
            }
            values[size++] = value;
        }

        double get(int index) {
            return values[index];
        }

        int size() {
            return size;
        }
    }

    private static final class IntList {
        private int[] values = new int[3 * 1024];
        private int size;

        void add(int value) {
            if (size == values.length) {
                values = Arrays.copyOf(values, size * 2);
            }
            values[size++] = value;
        }

        int get(int index) {
            return values[index];
        }

        int size() {
            return size;
        }
    }
}
