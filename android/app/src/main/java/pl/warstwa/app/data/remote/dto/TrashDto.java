package pl.warstwa.app.data.remote.dto;

import pl.warstwa.app.domain.TrashEntry;
import pl.warstwa.app.domain.Warehouse;

public final class TrashDto {

    public long id;
    public String name;
    public String deletedAt;

    public TrashEntry toDomain(Warehouse warehouse) {
        return new TrashEntry(id, name, deletedAt, warehouse);
    }
}