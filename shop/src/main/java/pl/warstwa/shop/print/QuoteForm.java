package pl.warstwa.shop.print;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** Opcje wydruku z formularza wyceny. Wartości domyślne pasują do większości zwykłych przedmiotów. */
public class QuoteForm {

    @NotBlank
    @Pattern(regexp = "[A-Z]{2,10}")
    private String material = "PLA";

    @Pattern(regexp = "DRAFT|STANDARD|FINE")
    private String quality = "STANDARD";

    @Min(10)
    @Max(100)
    private int infill = 20;

    @Min(1)
    @Max(50)
    private int quantity = 1;

    @Size(max = 40)
    private String color;

    @Min(10)
    @Max(400)
    private int scale = 100;

    /** Płyta projektu Bambu Studio; puste pole to wszystkie płyty. */
    @Min(1)
    @Max(50)
    private Integer plate;

    public static QuoteForm of(PrintModels.QuoteView quote) {
        QuoteForm form = new QuoteForm();
        form.material = quote.material();
        form.quality = quote.quality();
        form.infill = quote.infill();
        form.quantity = quote.quantity();
        form.color = quote.color();
        form.scale = quote.scale();
        form.plate = quote.plate();
        return form;
    }

    public PrintModels.QuoteOptions toOptions() {
        return new PrintModels.QuoteOptions(material, quality, infill, quantity,
                color == null || color.isBlank() ? null : color.trim(), scale, plate);
    }

    public Integer getPlate() {
        return plate;
    }

    public void setPlate(Integer plate) {
        this.plate = plate;
    }

    public String getMaterial() {
        return material;
    }

    public void setMaterial(String material) {
        this.material = material;
    }

    public String getQuality() {
        return quality;
    }

    public void setQuality(String quality) {
        this.quality = quality;
    }

    public int getInfill() {
        return infill;
    }

    public void setInfill(int infill) {
        this.infill = infill;
    }

    public int getQuantity() {
        return quantity;
    }

    public void setQuantity(int quantity) {
        this.quantity = quantity;
    }

    public int getScale() {
        return scale;
    }

    public void setScale(int scale) {
        this.scale = scale;
    }

    public String getColor() {
        return color;
    }

    public void setColor(String color) {
        this.color = color;
    }
}
