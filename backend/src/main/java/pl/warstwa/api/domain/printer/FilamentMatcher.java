package pl.warstwa.api.domain.printer;

import pl.warstwa.api.domain.inventory.Filament;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;

/**
 * Dopasowuje slot AMS do filamentu z magazynu po materiale i najbliższym kolorze.
 * Dzięki temu przy slocie widać stan w gramach także dla szpul bez RFID.
 */
public class FilamentMatcher {

    private static final double MAX_COLOR_DISTANCE = 60.0;

    public Optional<Filament> match(AmsSlot slot, List<Filament> filaments) {
        if (slot.isEmpty() || slot.colorHex() == null) {
            return Optional.empty();
        }
        int[] slotRgb = toRgb(slot.colorHex());
        return filaments.stream()
                .filter(filament -> !filament.isDeleted())
                .filter(filament -> filament.getMaterial().name().equalsIgnoreCase(slot.material()))
                .filter(filament -> colorDistance(slotRgb, toRgb(filament.getColorHex())) <= MAX_COLOR_DISTANCE)
                .min(Comparator.comparingDouble(filament -> colorDistance(slotRgb, toRgb(filament.getColorHex()))));
    }

    /** Przyjmuje "#RRGGBB" z magazynu i "RRGGBBAA" z raportu Bambu. */
    static int[] toRgb(String hex) {
        String clean = hex.startsWith("#") ? hex.substring(1) : hex;
        return new int[]{
                Integer.parseInt(clean.substring(0, 2), 16),
                Integer.parseInt(clean.substring(2, 4), 16),
                Integer.parseInt(clean.substring(4, 6), 16)
        };
    }

    static double colorDistance(int[] first, int[] second) {
        int red = first[0] - second[0];
        int green = first[1] - second[1];
        int blue = first[2] - second[2];
        return Math.sqrt(red * red + green * green + blue * blue);
    }
}
