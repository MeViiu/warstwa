package pl.warstwa.app.domain;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class PhotoSizingTest {

    @Test
    public void sampleSizeKeepsLongestSideAboveTarget() {
        assertEquals(1, PhotoSizing.sampleSize(1600, 1200, 2048));
        assertEquals(1, PhotoSizing.sampleSize(4000, 3000, 2048));
        assertEquals(2, PhotoSizing.sampleSize(4096, 3072, 2048));
        assertEquals(4, PhotoSizing.sampleSize(3000, 8192, 2048));
    }

    @Test
    public void finalScaleOnlyShrinks() {
        assertEquals(1f, PhotoSizing.scale(1600, 1200, 2048), 0f);
        assertEquals(0.5f, PhotoSizing.scale(2048, 4096, 2048), 0.0001f);
    }

    @Test
    public void exifOrientationBecomesRotation() {
        assertEquals(90, PhotoSizing.rotationDegrees(PhotoSizing.ORIENTATION_ROTATE_90));
        assertEquals(180, PhotoSizing.rotationDegrees(PhotoSizing.ORIENTATION_ROTATE_180));
        assertEquals(270, PhotoSizing.rotationDegrees(PhotoSizing.ORIENTATION_ROTATE_270));
        assertEquals(0, PhotoSizing.rotationDegrees(1));
        assertEquals(0, PhotoSizing.rotationDegrees(0));
    }
}
