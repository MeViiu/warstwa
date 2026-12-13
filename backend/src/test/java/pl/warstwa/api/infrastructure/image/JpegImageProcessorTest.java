package pl.warstwa.api.infrastructure.image;

import org.junit.jupiter.api.Test;
import pl.warstwa.api.application.inventory.ImageProcessor.ProcessedImage;
import pl.warstwa.api.application.inventory.InvalidImageException;

import javax.imageio.ImageIO;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class JpegImageProcessorTest {

    private final JpegImageProcessor processor = new JpegImageProcessor();

    static byte[] image(String format, int width, int height, int imageType) throws IOException {
        BufferedImage image = new BufferedImage(width, height, imageType);
        Graphics2D graphics = image.createGraphics();
        graphics.setColor(Color.ORANGE);
        graphics.fillOval(0, 0, width, height);
        graphics.dispose();
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        ImageIO.write(image, format, bytes);
        return bytes.toByteArray();
    }

    private static BufferedImage read(byte[] jpeg) throws IOException {
        return ImageIO.read(new ByteArrayInputStream(jpeg));
    }

    @Test
    void largePhotoIsScaledDownKeepingProportions() throws IOException {
        ProcessedImage result = processor.process(image("jpg", 3200, 1600, BufferedImage.TYPE_INT_RGB));

        assertThat(read(result.large()).getWidth()).isEqualTo(1600);
        assertThat(read(result.large()).getHeight()).isEqualTo(800);
        assertThat(read(result.thumbnail()).getWidth()).isEqualTo(480);
        assertThat(read(result.thumbnail()).getHeight()).isEqualTo(240);
        assertThat(JpegImageProcessor.isJpeg(result.large())).isTrue();
    }

    @Test
    void smallTransparentPngBecomesJpegOnWhiteWithoutUpscaling() throws IOException {
        ProcessedImage result = processor.process(image("png", 200, 300, BufferedImage.TYPE_INT_ARGB));

        BufferedImage large = read(result.large());
        assertThat(JpegImageProcessor.isJpeg(result.large())).isTrue();
        assertThat(large.getWidth()).isEqualTo(200);
        assertThat(large.getHeight()).isEqualTo(300);
        Color corner = new Color(large.getRGB(0, 0));
        assertThat(corner.getRed()).isGreaterThan(240);
        assertThat(corner.getBlue()).isGreaterThan(240);
    }

    @Test
    void textFileWithImageNameIsRejected() {
        byte[] script = "<script>alert(1)</script>".getBytes(StandardCharsets.UTF_8);

        assertThatThrownBy(() -> processor.process(script))
                .isInstanceOf(InvalidImageException.class)
                .hasMessageContaining("JPG i PNG");
    }

    @Test
    void emptyAndOversizedUploadsAreRejected() {
        assertThatThrownBy(() -> processor.process(new byte[0])).hasMessageContaining("pusty");
        assertThatThrownBy(() -> processor.process(null)).hasMessageContaining("pusty");
        byte[] huge = new byte[JpegImageProcessor.MAX_UPLOAD_BYTES + 1];
        huge[0] = (byte) 0xFF;
        huge[1] = (byte) 0xD8;
        huge[2] = (byte) 0xFF;
        assertThatThrownBy(() -> processor.process(huge)).hasMessageContaining("10 MB");
    }

    @Test
    void truncatedJpegIsRejected() throws IOException {
        byte[] jpeg = image("jpg", 400, 400, BufferedImage.TYPE_INT_RGB);

        assertThatThrownBy(() -> processor.process(Arrays.copyOf(jpeg, 40)))
                .isInstanceOf(InvalidImageException.class);
    }

    @Test
    void dimensionsAreCheckedBeforeDecoding() throws IOException {
        byte[] wide = image("png", JpegImageProcessor.MAX_SOURCE_SIDE + 1, 1, BufferedImage.TYPE_INT_RGB);

        assertThatThrownBy(() -> processor.process(wide)).hasMessageContaining("za duże");
    }

    @Test
    void recognisesFormatsByContent() {
        assertThat(JpegImageProcessor.isPng(new byte[]{(byte) 0x89, 'P', 'N', 'G', 13, 10, 26, 10, 0})).isTrue();
        assertThat(JpegImageProcessor.isPng(new byte[]{(byte) 0x89, 'P', 'N', 'G'})).isFalse();
        assertThat(JpegImageProcessor.isJpeg(new byte[]{(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, 0})).isTrue();
        assertThat(JpegImageProcessor.isJpeg(new byte[]{(byte) 0xFF, (byte) 0xD8, 0, 0})).isFalse();
    }
}
