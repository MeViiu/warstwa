package pl.warstwa.app.domain;

/**
 * To, co klient widzi o produkcie w sklepie WWW poza nazwą i ceną.
 *
 * @param material     materiał druku (PLA, PETG...) albo null
 * @param leadTimeDays ile dni roboczych trwa wykonanie, gdy produktu nie ma na półce
 */
public record ProductListing(ProductCategory category, String description, String descriptionEn, String material,
                             String color, boolean featured, int leadTimeDays) {

    public static final int DEFAULT_LEAD_TIME_DAYS = 3;
    public static final int MAX_LEAD_TIME_DAYS = 60;
    public static final int MAX_DESCRIPTION = 2000;

    /** Materiały do wyboru w formularzu; pierwsza pozycja oznacza „nie podano”. */
    public static final String[] MATERIALS = {"—", "PLA", "PETG", "ABS", "ASA", "TPU"};

    public static ProductListing defaults() {
        return new ProductListing(ProductCategory.OTHER, null, null, null, null, false, DEFAULT_LEAD_TIME_DAYS);
    }
}
