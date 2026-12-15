package pl.warstwa.app.domain;

/** Kategoria produktu w sklepie WWW (ta sama lista co na serwerze). */
public enum ProductCategory {
    KEYRINGS("Breloki"),
    HOME("Dom"),
    PLANTERS("Doniczki"),
    LAMPS("Lampy"),
    ORGANIZERS("Organizery"),
    GADGETS("Gadżety"),
    OTHER("Inne");

    private final String label;

    ProductCategory(String label) {
        this.label = label;
    }

    public String label() {
        return label;
    }

    public static ProductCategory fromName(String name) {
        for (ProductCategory category : values()) {
            if (category.name().equals(name)) {
                return category;
            }
        }
        return OTHER;
    }

    public static String[] labels() {
        ProductCategory[] all = values();
        String[] labels = new String[all.length];
        for (int i = 0; i < all.length; i++) {
            labels[i] = all[i].label;
        }
        return labels;
    }
}
