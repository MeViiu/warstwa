package pl.warstwa.shop.catalog;

/** Filtr dostępności w katalogu. Każda wartość sama decyduje, które produkty przepuszcza. */
public enum CatalogFilter {
    ALL("all") {
        @Override
        public boolean accepts(CatalogProduct product) {
            return true;
        }
    },
    IN_STOCK("now") {
        @Override
        public boolean accepts(CatalogProduct product) {
            return product.orderable();
        }
    },
    MADE_TO_ORDER("order") {
        @Override
        public boolean accepts(CatalogProduct product) {
            return !product.orderable();
        }
    };

    private final String param;

    CatalogFilter(String param) {
        this.param = param;
    }

    public abstract boolean accepts(CatalogProduct product);

    public String param() {
        return param;
    }

    public String messageKey() {
        return "filter." + param;
    }

    public static CatalogFilter fromParam(String value) {
        for (CatalogFilter filter : values()) {
            if (filter.param.equals(value)) {
                return filter;
            }
        }
        return ALL;
    }
}
