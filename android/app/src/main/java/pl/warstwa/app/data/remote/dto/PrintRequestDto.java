package pl.warstwa.app.data.remote.dto;

import com.google.gson.annotations.SerializedName;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

import pl.warstwa.app.domain.PrintJobStatus;

public record PrintRequestDto(
        long id,
        String number,
        String status,
        String staffNote,
        String customerName,
        String customerEmail,
        String customerPhone,
        @SerializedName("shippingMethod") String deliveryMethod,
        @SerializedName("lockerCode") String parcelLockerCode,
        @SerializedName("address") String shippingAddress,
        String notes,
        String fileName,
        BigDecimal volumeCm3,
        int sizeX,
        int sizeY,
        int sizeZ,
        @SerializedName("triangles") int triangleCount,
        String material,
        String quality,
        @SerializedName("infill") int infillPercent,
        int quantity,
        String color,
        @SerializedName("scale") int scalePercent,
        @SerializedName("parts") int partCount,
        Quote quote,
        BigDecimal shippingPrice,
        BigDecimal total,
        BigDecimal paidAmount,
        BigDecimal refundedAmount,
        String paymentReference,
        String paidAt,
        String orderedAt,
        String shippedAt,
        String language,
        @SerializedName("plate") Integer selectedPlate,
        @SerializedName("plateName") String selectedPlateName,
        int plateCount,
        List<PlateInfo> plates
) {
    public record PlateInfo(
            int number,
            String name,
            @SerializedName("parts") int objects,
            @SerializedName("thumbnail") boolean hasThumbnail
    ) {
    }

    public record Quote(
            BigDecimal gramsPerPiece,
            BigDecimal hoursPerPiece,
            BigDecimal materialCost,
            BigDecimal energyCost,
            BigDecimal machineCost,
            BigDecimal labourCost,
            BigDecimal margin,
            boolean minimumApplied,
            Integer readyInDays
    ) {
        public BigDecimal gramsPerPiece() {
            return gramsPerPiece == null ? BigDecimal.ZERO : gramsPerPiece;
        }

        public BigDecimal hoursPerPiece() {
            return hoursPerPiece == null ? BigDecimal.ZERO : hoursPerPiece;
        }
    }

    @Override
    public Quote quote() {
        return quote != null ? quote : new Quote(BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO,
                BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, BigDecimal.ZERO, false, null);
    }

    public PrintJobStatus jobStatus() {
        return PrintJobStatus.fromName(status);
    }

    public boolean inEnglish() {
        return "EN".equalsIgnoreCase(language);
    }

    public boolean paid() {
        return (paidAmount != null && paidAmount.signum() > 0) || (paidAt != null && !paidAt.isBlank());
    }

    public BigDecimal refundable() {
        BigDecimal base = paidAmount != null ? paidAmount : (paid() && total != null ? total : BigDecimal.ZERO);
        BigDecimal refunded = refundedAmount != null ? refundedAmount : BigDecimal.ZERO;
        BigDecimal left = base.subtract(refunded);
        return left.signum() > 0 ? left : BigDecimal.ZERO;
    }

    public boolean canRefund() {
        return paid() && refundable().signum() > 0;
    }

    public boolean hasRefunds() {
        return refundedAmount != null && refundedAmount.signum() > 0;
    }

    public boolean singlePlate() {
        return selectedPlate != null;
    }

    public List<PlateInfo> safePlates() {
        return plates == null ? Collections.emptyList() : plates;
    }

    public List<PlateInfo> platesToPrint() {
        if (selectedPlate == null) {
            return Collections.emptyList();
        }
        return safePlates().stream()
                .filter(plate -> plate.number() == selectedPlate)
                .collect(Collectors.toList());
    }

    public List<PlateInfo> thumbnailsToShow() {
        List<PlateInfo> source = selectedPlate != null ? platesToPrint() : safePlates();
        return source.stream().filter(PlateInfo::hasThumbnail).collect(Collectors.toList());
    }

    public String plateLabel() {
        if (selectedPlate != null) {
            StringBuilder label = new StringBuilder("Płyta ").append(selectedPlate);
            if (selectedPlateName != null && !selectedPlateName.isBlank()) {
                label.append(": ").append(selectedPlateName.trim());
            }
            if (plateCount > 1) {
                label.append(" (z ").append(plateCount).append(" w projekcie)");
            }
            return label.toString();
        }
        if (plateCount > 1) {
            return "Wszystkie płyty (" + plateCount + ")";
        }
        return "Cały plik";
    }

    public String optionsSummary() {
        List<String> parts = new ArrayList<>();
        if (material != null && !material.isBlank()) {
            parts.add(material);
        }
        parts.add(quantity + " szt.");
        parts.add(infillPercent + "%");
        parts.add(qualityLabel());
        if (scalePercent > 0 && scalePercent != 100) {
            parts.add("skala " + scalePercent + "%");
        }
        if (partCount > 1) {
            parts.add(partCount + " części");
        }
        if (selectedPlate != null) {
            parts.add("płyta " + selectedPlate);
        }
        if (color != null && !color.isBlank()) {
            parts.add(color.trim());
        }
        return String.join(" · ", parts);
    }

    private String qualityLabel() {
        if ("FINE".equalsIgnoreCase(quality)) {
            return "Dokładna 0,12 mm";
        }
        if ("DRAFT".equalsIgnoreCase(quality)) {
            return "Robocza 0,28 mm";
        }
        return "Standardowa 0,20 mm";
    }

    public String deliveryLabel() {
        if ("PARCEL_LOCKER".equalsIgnoreCase(deliveryMethod)) {
            return parcelLockerCode != null && !parcelLockerCode.isBlank()
                    ? "Paczkomat " + parcelLockerCode.trim()
                    : "Paczkomat";
        }
        if ("COURIER".equalsIgnoreCase(deliveryMethod)) {
            return shippingAddress != null && !shippingAddress.isBlank()
                    ? "Kurier: " + shippingAddress.trim()
                    : "Kurier";
        }
        return "Odbiór osobisty";
    }
}