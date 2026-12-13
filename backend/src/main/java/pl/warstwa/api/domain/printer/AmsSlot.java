package pl.warstwa.api.domain.printer;

/**
 * Jeden slot AMS. {@code remainPercent} podaje drukarka tylko dla szpul Bambu z RFID;
 * dla innych producentów wynosi -1 i ilość trzeba brać z magazynu.
 */
public record AmsSlot(int amsIndex, int trayIndex, String material, String colorHex, int remainPercent, boolean active) {

    public static final int UNKNOWN_REMAIN = -1;

    public boolean remainKnown() {
        return remainPercent >= 0;
    }

    public boolean isLow(int thresholdPercent) {
        return remainKnown() && remainPercent < thresholdPercent;
    }

    public boolean isEmpty() {
        return material == null || material.isBlank();
    }
}
