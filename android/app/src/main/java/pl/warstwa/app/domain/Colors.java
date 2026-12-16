package pl.warstwa.app.domain;

/** Kolory szpul i slotów AMS. Czysta Java, żeby dało się to testować bez Androida. */
public final class Colors {

    public static final int NEUTRAL = 0xFF9AA0BD;
    private static final int OPAQUE = 0xFF000000;
    private static final double DARK_LUMINANCE = 140;

    private Colors() {
    }

    /** Przyjmuje "#RRGGBB" z magazynu i "RRGGBBAA" z raportu drukarki Bambu. */
    public static int parse(String hex) {
        if (hex == null) {
            return NEUTRAL;
        }
        String clean = hex.startsWith("#") ? hex.substring(1) : hex;
        if (clean.length() < 6) {
            return NEUTRAL;
        }
        try {
            return OPAQUE | Integer.parseInt(clean.substring(0, 6), 16);
        } catch (NumberFormatException e) {
            return NEUTRAL;
        }
    }

    /** Czy na tym tle lepiej czytać biały tekst. */
    public static boolean isDark(int color) {
        int red = (color >> 16) & 0xFF;
        int green = (color >> 8) & 0xFF;
        int blue = color & 0xFF;
        return 0.299 * red + 0.587 * green + 0.114 * blue < DARK_LUMINANCE;
    }
}
