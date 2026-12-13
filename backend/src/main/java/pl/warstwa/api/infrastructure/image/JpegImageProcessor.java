package pl.warstwa.api.infrastructure.image;

import org.springframework.stereotype.Component;
import pl.warstwa.api.application.inventory.ImageProcessor;
import pl.warstwa.api.application.inventory.InvalidImageException;

import javax.imageio.IIOImage;
import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.ImageWriteParam;
import javax.imageio.ImageWriter;
import javax.imageio.stream.ImageInputStream;
import javax.imageio.stream.ImageOutputStream;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.Iterator;

/**
 * Przyjmuje tylko JPEG i PNG rozpoznane po zawartości pliku (nie po nazwie ani nagłówku Content-Type).
 * Wymiary są sprawdzane przed dekodowaniem, żeby „bomba dekompresyjna” nie zajęła pamięci serwera.
 * Wynik jest rysowany od nowa i zapisywany jako JPEG, więc znikają metadane (np. położenie GPS z telefonu)
 * i wszystko, co ktoś mógł dokleić do pliku.
 */
@Component
public class JpegImageProcessor implements ImageProcessor {

    static final int MAX_UPLOAD_BYTES = 10 * 1024 * 1024;
    static final int MAX_SOURCE_SIDE = 8000;
    static final long MAX_SOURCE_PIXELS = 40_000_000L;
    static final int LARGE_SIDE = 1600;
    static final int THUMBNAIL_SIDE = 480;
    private static final float QUALITY = 0.85f;

    @Override
    public ProcessedImage process(byte[] upload) {
        if (upload == null || upload.length == 0) {
            throw new InvalidImageException("Plik jest pusty");
        }
        if (upload.length > MAX_UPLOAD_BYTES) {
            throw new InvalidImageException("Zdjęcie może mieć najwyżej 10 MB");
        }
        if (!isJpeg(upload) && !isPng(upload)) {
            throw new InvalidImageException("Dozwolone są tylko zdjęcia JPG i PNG");
        }
        BufferedImage source = decode(upload);
        return new ProcessedImage(encode(scaled(source, LARGE_SIDE)), encode(scaled(source, THUMBNAIL_SIDE)));
    }

    static boolean isJpeg(byte[] data) {
        return data.length > 3 && (data[0] & 0xFF) == 0xFF && (data[1] & 0xFF) == 0xD8 && (data[2] & 0xFF) == 0xFF;
    }

    static boolean isPng(byte[] data) {
        return data.length > 8 && (data[0] & 0xFF) == 0x89 && data[1] == 'P' && data[2] == 'N' && data[3] == 'G';
    }

    private static BufferedImage decode(byte[] upload) {
        try (ImageInputStream input = ImageIO.createImageInputStream(new ByteArrayInputStream(upload))) {
            Iterator<ImageReader> readers = ImageIO.getImageReaders(input);
            if (!readers.hasNext()) {
                throw new InvalidImageException("Nie udało się odczytać zdjęcia");
            }
            ImageReader reader = readers.next();
            try {
                reader.setInput(input, true, true);
                int width = reader.getWidth(0);
                int height = reader.getHeight(0);
                if (width > MAX_SOURCE_SIDE || height > MAX_SOURCE_SIDE || (long) width * height > MAX_SOURCE_PIXELS) {
                    throw new InvalidImageException("Zdjęcie jest za duże (najwyżej " + MAX_SOURCE_SIDE + " px na bok)");
                }
                return reader.read(0);
            } finally {
                reader.dispose();
            }
        } catch (IOException | RuntimeException e) {
            if (e instanceof InvalidImageException invalid) {
                throw invalid;
            }
            throw new InvalidImageException("Plik jest uszkodzony albo nie jest zdjęciem");
        }
    }

    /** Pomniejsza z zachowaniem proporcji (nigdy nie powiększa) i kładzie przezroczystość na białe tło. */
    static BufferedImage scaled(BufferedImage source, int maxSide) {
        double ratio = Math.min(1.0, (double) maxSide / Math.max(source.getWidth(), source.getHeight()));
        int width = Math.max(1, (int) Math.round(source.getWidth() * ratio));
        int height = Math.max(1, (int) Math.round(source.getHeight() * ratio));
        BufferedImage target = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        Graphics2D graphics = target.createGraphics();
        try {
            graphics.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
            graphics.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
            graphics.setColor(Color.WHITE);
            graphics.fillRect(0, 0, width, height);
            graphics.drawImage(source, 0, 0, width, height, null);
        } finally {
            graphics.dispose();
        }
        return target;
    }

    private static byte[] encode(BufferedImage image) {
        ImageWriter writer = ImageIO.getImageWritersByFormatName("jpeg").next();
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (ImageOutputStream output = ImageIO.createImageOutputStream(bytes)) {
            ImageWriteParam params = writer.getDefaultWriteParam();
            params.setCompressionMode(ImageWriteParam.MODE_EXPLICIT);
            params.setCompressionQuality(QUALITY);
            writer.setOutput(output);
            writer.write(null, new IIOImage(image, null, null), params);
        } catch (IOException e) {
            throw new IllegalStateException("Nie udało się zapisać zdjęcia", e);
        } finally {
            writer.dispose();
        }
        return bytes.toByteArray();
    }
}
