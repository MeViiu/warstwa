package pl.warstwa.api.infrastructure.model;

import org.junit.jupiter.api.Test;
import pl.warstwa.api.domain.quote.ModelAnalysis;
import pl.warstwa.api.domain.quote.TestModels;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.zip.CRC32;

import static org.assertj.core.api.Assertions.assertThat;

class PlateThumbnailsTest {

    @Test
    void thumbnailIsRedrawnSmallerWithTransparency() throws IOException {
        byte[] png = PlateThumbnails.sanitize(TestModels.png(512, 384)).orElseThrow();

        BufferedImage image = ImageIO.read(new ByteArrayInputStream(png));
        assertThat(image.getWidth()).isEqualTo(PlateThumbnails.SIDE);
        assertThat(image.getHeight()).isEqualTo(240);
        assertThat(image.getColorModel().hasAlpha()).isTrue();
        assertThat(PlateThumbnails.sanitize(TestModels.png(100, 50)).map(this::width)).contains(100);
    }

    @Test
    void metadataHiddenInThePngDoesNotSurvive() throws IOException {
        byte[] withText = withTextChunk(TestModels.png(64, 64), "Comment", "<script>alert(1)</script>");
        assertThat(new String(withText, StandardCharsets.ISO_8859_1)).contains("<script>");

        byte[] clean = PlateThumbnails.sanitize(withText).orElseThrow();

        assertThat(new String(clean, StandardCharsets.ISO_8859_1)).doesNotContain("<script>");
    }

    @Test
    void suspiciousFilesHaveNoThumbnail() throws IOException {
        assertThat(PlateThumbnails.sanitize(null)).isEmpty();
        assertThat(PlateThumbnails.sanitize(new byte[0])).isEmpty();
        assertThat(PlateThumbnails.sanitize("<html>nie obrazek</html>".getBytes(StandardCharsets.UTF_8))).isEmpty();
        byte[] jpeg = new byte[]{(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, 0, 0, 0, 0, 0, 0, 0};
        assertThat(PlateThumbnails.sanitize(jpeg)).isEmpty();
        byte[] broken = Arrays.copyOf(TestModels.png(64, 64), 40);
        assertThat(PlateThumbnails.sanitize(broken)).isEmpty();
        assertThat(PlateThumbnails.sanitize(new byte[PlateThumbnails.MAX_BYTES + 1])).isEmpty();
        assertThat(PlateThumbnails.sanitize(TestModels.png(PlateThumbnails.MAX_SOURCE_SIDE + 1, 10))).isEmpty();
        assertThat(PlateThumbnails.sanitize(TestModels.png(PlateThumbnails.MAX_SOURCE_SIDE, 10))).isPresent();
    }

    @Test
    void headerClaimingHugeImageIsRejectedBeforeDecoding() throws IOException {
        byte[] png = TestModels.png(16, 16);
        ByteBuffer.wrap(png, 16, 8).putInt(60_000).putInt(60_000);
        fixCrc(png, 12, 17);

        assertThat(PlateThumbnails.sanitize(png)).isEmpty();
    }

    @Test
    void analyzerAttachesThumbnailsToTheirPlates() throws IOException {
        ModelAnalysis analysis = new ModelFileAnalyzer().analyze(TestModels.bambuPlatesWithThumbnail());

        assertThat(analysis.plates().get(0).hasThumbnail()).isTrue();
        assertThat(analysis.plates().get(1).hasThumbnail()).isFalse();
        assertThat(analysis.thumbnails()).containsOnlyKeys(1);
        assertThat(width(analysis.thumbnails().get(1))).isEqualTo(PlateThumbnails.SIDE);
        assertThat(new ModelFileAnalyzer().analyze(TestModels.bambuPlates()).thumbnails()).isEmpty();
    }

    private int width(byte[] png) {
        try {
            return ImageIO.read(new ByteArrayInputStream(png)).getWidth();
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }

    /** Dokleja do PNG fragment tEXt (np. komentarz) zaraz po nagłówku IHDR. */
    private static byte[] withTextChunk(byte[] png, String key, String text) throws IOException {
        byte[] data = (key + "\0" + text).getBytes(StandardCharsets.ISO_8859_1);
        ByteArrayOutputStream chunk = new ByteArrayOutputStream();
        chunk.write(ByteBuffer.allocate(4).putInt(data.length).array());
        byte[] typeAndData = new byte[4 + data.length];
        System.arraycopy("tEXt".getBytes(StandardCharsets.US_ASCII), 0, typeAndData, 0, 4);
        System.arraycopy(data, 0, typeAndData, 4, data.length);
        chunk.write(typeAndData);
        CRC32 crc = new CRC32();
        crc.update(typeAndData);
        chunk.write(ByteBuffer.allocate(4).putInt((int) crc.getValue()).array());
        int afterHeader = 8 + 25;
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        out.write(png, 0, afterHeader);
        out.write(chunk.toByteArray());
        out.write(png, afterHeader, png.length - afterHeader);
        return out.toByteArray();
    }

    /** Przelicza sumę kontrolną fragmentu PNG zaczynającego się typem na pozycji {@code typeOffset}. */
    private static void fixCrc(byte[] png, int typeOffset, int length) {
        CRC32 crc = new CRC32();
        crc.update(png, typeOffset, length);
        ByteBuffer.wrap(png, typeOffset + length, 4).putInt((int) crc.getValue());
    }
}
