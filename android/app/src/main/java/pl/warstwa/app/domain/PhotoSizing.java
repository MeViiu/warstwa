package pl.warstwa.app.domain;

/**
 * Rachunki przy przygotowaniu zdjęcia do wysłania: jak mocno zmniejszyć przy dekodowaniu
 * i o ile obrócić według znacznika orientacji z aparatu (EXIF).
 */
public final class PhotoSizing {

    /** Serwer i tak zmniejsza do 1600 px; większe zdjęcie to tylko dłuższe wysyłanie przez sieć. */
    public static final int MAX_SIDE = 2048;

    /* Wartości znacznika Orientation ze standardu EXIF. */
    static final int ORIENTATION_ROTATE_90 = 6;
    static final int ORIENTATION_ROTATE_180 = 3;
    static final int ORIENTATION_ROTATE_270 = 8;

    private PhotoSizing() {
    }

    /** Największa potęga dwójki, przy której dłuższy bok nadal ma co najmniej {@code maxSide}. */
    public static int sampleSize(int width, int height, int maxSide) {
        int longest = Math.max(width, height);
        int sample = 1;
        while (longest / (sample * 2) >= maxSide) {
            sample *= 2;
        }
        return sample;
    }

    /** Współczynnik końcowego pomniejszenia (1 = bez zmian). */
    public static float scale(int width, int height, int maxSide) {
        int longest = Math.max(width, height);
        return longest <= maxSide ? 1f : (float) maxSide / longest;
    }

    public static int rotationDegrees(int exifOrientation) {
        return switch (exifOrientation) {
            case ORIENTATION_ROTATE_90 -> 90;
            case ORIENTATION_ROTATE_180 -> 180;
            case ORIENTATION_ROTATE_270 -> 270;
            default -> 0;
        };
    }
}
