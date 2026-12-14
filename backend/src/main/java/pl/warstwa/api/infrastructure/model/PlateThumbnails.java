package pl.warstwa.api.infrastructure.model;

import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.stream.ImageInputStream;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.Iterator;
import java.util.Optional;

/**
 * Miniatury płyt z projektu Bambu Studio ({@code Metadata/plate_N.png}). Plik pochodzi od klienta,
 * więc nie jest podawany dalej w oryginale: tylko PNG, wymiary sprawdzone przed dekodowaniem
 * (ochrona przed „bombą dekompresyjną”), obraz narysowany od nowa i zapisany jako nowy PNG bez metadanych.
 * Miniatura jest dodatkiem: gdy coś jest nie tak, płyta po prostu jej nie ma, a wycena działa dalej.
 */
final class PlateThumbnails {

    static final int MAX_BYTES = 2 * 1024 * 1024;
    static final int MAX_SOURCE_SIDE = 2048;
    static final int SIDE = 320;

    private PlateThumbnails() {
    }

    static Optional<byte[]> sanitize(byte[] png) {
        if (png == null || png.length == 0 || png.length > MAX_BYTES || !isPng(png)) {
            return Optional.empty();
        }
        try {
            BufferedImage source = decode(png);
            return source == null ? Optional.empty() : Optional.of(encode(scaled(source)));
        } catch (IOException | RuntimeException e) {
            return Optional.empty();
        }
    }

    static boolean isPng(byte[] data) {
        return data.length > 8 && (data[0] & 0xFF) == 0x89 && data[1] == 'P' && data[2] == 'N' && data[3] == 'G';
    }

    private static BufferedImage decode(byte[] png) throws IOException {
        try (ImageInputStream input = ImageIO.createImageInputStream(new ByteArrayInputStream(png))) {
            Iterator<ImageReader> readers = ImageIO.getImageReadersByFormatName("png");
            if (!readers.hasNext()) {
                return null;
            }
            ImageReader reader = readers.next();
            try {
                reader.setInput(input, true, true);
                int width = reader.getWidth(0);
                int height = reader.getHeight(0);
                if (width < 1 || height < 1 || width > MAX_SOURCE_SIDE || height > MAX_SOURCE_SIDE) {
                    return null;
                }
                return reader.read(0);
            } finally {
                reader.dispose();
            }
        }
    }

    /** Pomniejsza z zachowaniem proporcji i przezroczystości (tło sklepu jest jasne albo ciemne). */
    private static BufferedImage scaled(BufferedImage source) {
        double ratio = Math.min(1.0, (double) SIDE / Math.max(source.getWidth(), source.getHeight()));
        int width = Math.max(1, (int) Math.round(source.getWidth() * ratio));
        int height = Math.max(1, (int) Math.round(source.getHeight() * ratio));
        BufferedImage target = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
        Graphics2D graphics = target.createGraphics();
        try {
            graphics.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
            graphics.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
            graphics.drawImage(source, 0, 0, width, height, null);
        } finally {
            graphics.dispose();
        }
        return target;
    }

    private static byte[] encode(BufferedImage image) throws IOException {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        if (!ImageIO.write(image, "png", bytes)) {
            throw new IOException("Brak zapisu PNG");
        }
        return bytes.toByteArray();
    }
}
