package pl.warstwa.api.application.printer;

import pl.warstwa.api.domain.inventory.Filament;
import pl.warstwa.api.domain.printer.AmsSlot;
import pl.warstwa.api.domain.printer.Printer;
import pl.warstwa.api.domain.printer.PrinterSnapshot;

import java.util.List;

public record PrinterStatus(Printer printer, PrinterSnapshot snapshot, List<MatchedSlot> slots) {

    /** Slot AMS razem z dopasowanym filamentem z magazynu ({@code filament} może być null). */
    public record MatchedSlot(AmsSlot slot, Filament filament) {
    }
}
