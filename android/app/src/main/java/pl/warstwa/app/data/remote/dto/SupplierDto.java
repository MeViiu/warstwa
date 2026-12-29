package pl.warstwa.app.data.remote.dto;

import com.google.gson.annotations.SerializedName;

public record SupplierDto(
        long id,
        String name,
        String email,
        String phone,
        @SerializedName("note") String notes
) {
}