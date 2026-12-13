package pl.warstwa.api.web.inventory;

import com.fasterxml.jackson.annotation.JsonSubTypes;
import com.fasterxml.jackson.annotation.JsonTypeInfo;
import pl.warstwa.api.application.inventory.MaterialDraft;

/**
 * Polimorficzne żądanie: pole {@code "kind"} decyduje, czy w treści jest filament, czy akcesorium.
 * Stan magazynowy ({@code quantity}) jest brany pod uwagę tylko przy tworzeniu.
 */
@JsonTypeInfo(use = JsonTypeInfo.Id.NAME, property = "kind")
@JsonSubTypes({
        @JsonSubTypes.Type(value = FilamentRequest.class, name = "FILAMENT"),
        @JsonSubTypes.Type(value = AccessoryRequest.class, name = "ACCESSORY")
})
public sealed interface MaterialRequest extends MaterialDraft permits FilamentRequest, AccessoryRequest {

    /** Kopia bez ceny zakupu: magazynier nie widzi cen, więc nie może ich też zmieniać. */
    MaterialRequest withoutPurchasePrice();
}
