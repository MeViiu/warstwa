package pl.warstwa.app.domain;

import java.time.ZoneId;

/** Rekord w koszu: materiał albo produkt przeniesiony do kosza (soft delete). */
public record TrashEntry(long id, String name, String deletedAt, Warehouse warehouse) {

    public String displayDate(ZoneId zone) {
        return Dates.display(deletedAt, zone);
    }
}
