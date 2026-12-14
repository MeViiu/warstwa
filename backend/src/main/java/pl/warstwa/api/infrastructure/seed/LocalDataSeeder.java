package pl.warstwa.api.infrastructure.seed;

import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import pl.warstwa.api.domain.employee.Employee;
import pl.warstwa.api.domain.employee.Role;
import pl.warstwa.api.domain.inventory.Accessory;
import pl.warstwa.api.domain.inventory.Filament;
import pl.warstwa.api.domain.inventory.FilamentMaterial;
import pl.warstwa.api.domain.inventory.Personalization;
import pl.warstwa.api.domain.inventory.Product;
import pl.warstwa.api.domain.inventory.ProductCategory;
import pl.warstwa.api.domain.inventory.ShopListing;
import pl.warstwa.api.domain.order.CustomerOrder;
import pl.warstwa.api.domain.printer.ConnectionType;
import pl.warstwa.api.domain.printer.Printer;
import pl.warstwa.api.domain.production.Recipe;
import pl.warstwa.api.domain.purchase.Supplier;
import pl.warstwa.api.infrastructure.persistence.EmployeeRepository;
import pl.warstwa.api.infrastructure.persistence.MaterialRepository;
import pl.warstwa.api.infrastructure.persistence.OrderRepository;
import pl.warstwa.api.infrastructure.persistence.PrinterRepository;
import pl.warstwa.api.infrastructure.persistence.ProductRepository;
import pl.warstwa.api.infrastructure.persistence.RecipeRepository;
import pl.warstwa.api.infrastructure.persistence.SupplierRepository;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

/** Wypełnia pustą bazę przykładowymi danymi przy pierwszym uruchomieniu w profilu "local". */
@Component
@ConditionalOnProperty(prefix = "warstwa.seed", name = "enabled", havingValue = "true")
public class LocalDataSeeder implements ApplicationRunner {

    private static final Map<String, String> ENGLISH_NAMES = Map.of(
            "BRL-LOGO", "Logo Keyring",
            "DON-SPI-M", "Spiral Planter M",
            "LMP-LOWPOLY", "Low-Poly Lamp",
            "ORG-BIURKO", "Desk Organiser",
            "PDK-KUBEK", "Mug Coaster");

    private static final Map<String, ShopListing> LISTINGS = Map.of(
            "BRL-LOGO", new ShopListing(ProductCategory.KEYRINGS,
                    "Lekki brelok z wypukłym logo, drukowany z PLA. Metalowe kółko i łańcuszek w zestawie. "
                            + "Na zamówienie wykonamy go z Twoim napisem lub logo firmy.",
                    "Lightweight keyring with a raised logo, printed in PLA. Metal ring and chain included. "
                            + "We can make it with your own text or company logo.",
                    FilamentMaterial.PLA, "czarny", true, 2),
            "DON-SPI-M", new ShopListing(ProductCategory.PLANTERS,
                    "Doniczka o spiralnym, falującym wzorze. Średnica 12 cm, z podstawką odprowadzającą wodę. "
                            + "Druk z PETG, odporny na wilgoć i słońce.",
                    "Planter with a spiralling wave pattern. 12 cm diameter, with a drainage saucer. "
                            + "Printed in moisture- and UV-resistant PETG.",
                    FilamentMaterial.PETG, "pomarańczowy", true, 3),
            "LMP-LOWPOLY", new ShopListing(ProductCategory.LAMPS,
                    "Lampka nocna z geometrycznym kloszem low-poly, który rzuca na ścianę wzór z trójkątów. "
                            + "Oprawka E14 i przewód z włącznikiem w zestawie.",
                    "Night lamp with a geometric low-poly shade that casts a triangle pattern on the wall. "
                            + "E14 socket and switched cable included.",
                    FilamentMaterial.PLA, "biały", true, 5),
            "ORG-BIURKO", new ShopListing(ProductCategory.ORGANIZERS,
                    "Organizer z przegródkami na długopisy, karteczki i telefon. Porządek na biurku bez kleju i śrub.",
                    "Organiser with compartments for pens, sticky notes and a phone. A tidy desk with no glue or screws.",
                    FilamentMaterial.PETG, "niebieski", false, 4),
            "PDK-KUBEK", new ShopListing(ProductCategory.HOME,
                    "Podstawka pod kubek z antypoślizgowym spodem. Wytrzymuje gorące napoje do 80°C.",
                    "Mug coaster with a non-slip base. Withstands hot drinks up to 80°C.",
                    FilamentMaterial.PETG, "czarny", false, 2));

    private final SeedProperties properties;
    private final PasswordEncoder passwordEncoder;
    private final EmployeeRepository employees;
    private final MaterialRepository materials;
    private final ProductRepository products;
    private final RecipeRepository recipes;
    private final PrinterRepository printers;
    private final OrderRepository orders;
    private final SupplierRepository suppliers;

    public LocalDataSeeder(SeedProperties properties, PasswordEncoder passwordEncoder, EmployeeRepository employees,
                           MaterialRepository materials, ProductRepository products, RecipeRepository recipes,
                           PrinterRepository printers, OrderRepository orders, SupplierRepository suppliers) {
        this.properties = properties;
        this.passwordEncoder = passwordEncoder;
        this.employees = employees;
        this.materials = materials;
        this.products = products;
        this.recipes = recipes;
        this.printers = printers;
        this.orders = orders;
        this.suppliers = suppliers;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (employees.count() == 0) {
            seedAll();
        }
        fillEnglishNames();
        fillShopListings();
        addSampleCatalog();
        fillPersonalization();
        if (suppliers.count() == 0) {
            suppliers.save(new Supplier("Dostawca filamentów", "filamenty@example.com", "+48 600 000 001",
                    "Dostawa 2–3 dni robocze"));
            suppliers.save(new Supplier("Hurtownia akcesoriów", "akcesoria@example.com", null,
                    "Kółka, łańcuszki, magnesy, opakowania"));
        }
    }

    /** Angielskie nazwy przykładowych produktów; uzupełnia też bazę utworzoną przed dodaniem sklepu PL/EN. */
    private void fillEnglishNames() {
        products.findAllByDeletedAtIsNullOrderByIdAsc().stream()
                .filter(product -> product.getNameEn() == null)
                .forEach(product -> product.changeEnglishName(ENGLISH_NAMES.get(product.getSku())));
    }

    /** Opisy sklepu dla przykładowych produktów; uzupełnia też bazę utworzoną przed dodaniem tych pól. */
    private void fillShopListings() {
        products.findAllByDeletedAtIsNullOrderByIdAsc().stream()
                .filter(product -> product.shopListing().description() == null && LISTINGS.containsKey(product.getSku()))
                .forEach(product -> product.changeShopListing(LISTINGS.get(product.getSku())));
    }

    /** Przykładowa personalizacja: imię na breloku (wymagane) i napis na doniczce (za dopłatą). */
    private void fillPersonalization() {
        Map<String, Personalization> samples = Map.of(
                "BRL-IMIE", new Personalization("Imię na breloku", "Name on the keyring", 12, true, BigDecimal.ZERO),
                "DON-HEX-S", new Personalization("Napis na doniczce", "Text on the planter", 20, false,
                        new BigDecimal("5.00")));
        products.findAllByDeletedAtIsNullOrderByIdAsc().stream()
                .filter(product -> samples.containsKey(product.getSku()) && !product.personalization().enabled())
                .forEach(product -> product.changePersonalization(samples.get(product.getSku())));
    }

    /**
     * Dodatkowe produkty, żeby filtry i kategorie sklepu miały co pokazać. Dodawane raz: jeśli istnieje
     * którykolwiek z tych kodów (także w koszu), nic się nie dzieje.
     */
    private void addSampleCatalog() {
        List<SampleProduct> samples = List.of(
                new SampleProduct("BRL-IMIE", "Brelok z imieniem", "Name Keyring", "12.00", 25, "S1, półka 3",
                        new ShopListing(ProductCategory.KEYRINGS,
                                "Brelok z wybranym imieniem, wycięty w kształcie napisu. Wysyłka zwykle w 2 dni.",
                                "Keyring cut out in the shape of a chosen name. Usually ships in 2 days.",
                                FilamentMaterial.PLA, "złoty", false, 2)),
                new SampleProduct("BRL-KOT", "Brelok Kot", "Cat Keyring", "14.00", 0, "S1, półka 3",
                        new ShopListing(ProductCategory.KEYRINGS,
                                "Wesoły kot z ruchomym ogonem, drukowany w jednym kawałku bez montażu.",
                                "A cheerful cat with a moving tail, printed in one piece with no assembly.",
                                FilamentMaterial.PLA, "pomarańczowy", false, 3)),
                new SampleProduct("DON-HEX-S", "Doniczka Heksagon S", "Hexagon Planter S", "29.00", 9, "S2, półka 3",
                        new ShopListing(ProductCategory.PLANTERS,
                                "Mała sześciokątna doniczka na sukulenty. Pasuje do zestawów na parapet.",
                                "Small hexagonal planter for succulents. Stacks nicely on a windowsill.",
                                FilamentMaterial.PETG, "biały", false, 3)),
                new SampleProduct("GAD-STOJAK", "Stojak na telefon", "Phone Stand", "24.00", 18, "S3, półka 3",
                        new ShopListing(ProductCategory.GADGETS,
                                "Składany stojak na telefon z regulacją kąta. Działa w pionie i w poziomie.",
                                "Foldable phone stand with adjustable angle. Works in portrait and landscape.",
                                FilamentMaterial.PETG, "czarny", true, 2)),
                new SampleProduct("GAD-KOSTKA", "Kostka fidget", "Fidget Cube", "32.00", 4, "S3, półka 3",
                        new ShopListing(ProductCategory.GADGETS,
                                "Kostka z ruchomymi elementami drukowanymi w całości (print-in-place). Cicha i wytrzymała.",
                                "Cube with moving parts printed in place. Quiet and durable.",
                                FilamentMaterial.PLA, "niebieski", false, 3)),
                new SampleProduct("HOM-WAZON", "Wazon Twist", "Twist Vase", "49.00", 3, "S2, półka 1",
                        new ShopListing(ProductCategory.HOME,
                                "Skręcany wazon do suszonych kwiatów. Wysokość 22 cm, matowe wykończenie.",
                                "Twisted vase for dried flowers. 22 cm tall with a matte finish.",
                                FilamentMaterial.PLA, "biały", true, 4)),
                new SampleProduct("ORG-KABLE", "Organizer na kable", "Cable Organiser", "16.00", 30, "S3, półka 2",
                        new ShopListing(ProductCategory.ORGANIZERS,
                                "Zestaw 5 klipsów na kable przyklejanych do biurka. Koniec z kablami na podłodze.",
                                "Set of 5 desk-mounted cable clips. No more cables on the floor.",
                                FilamentMaterial.TPU, "czarny", false, 2)));
        if (samples.stream().anyMatch(sample -> products.existsBySku(sample.sku()))) {
            return;
        }
        for (SampleProduct sample : samples) {
            Product product = new Product(sample.sku(), sample.name(), new BigDecimal(sample.price()),
                    amount(sample.quantity()), amount(2), sample.location());
            product.changeEnglishName(sample.nameEn());
            product.changeShopListing(sample.listing());
            products.save(product);
        }
    }

    private record SampleProduct(String sku, String name, String nameEn, String price, int quantity, String location,
                                 ShopListing listing) {
    }

    private void seedAll() {
        seedEmployees();
        Filament plaBlack = materials.save(filament("PLA czarny", FilamentMaterial.PLA, "#000000", 3740, 500, "Regał B, półka 1"));
        materials.save(filament("PETG niebieski", FilamentMaterial.PETG, "#0A2CA5", 220, 300, "AMS P-04, slot 1"));
        materials.save(filament("PETG pomarańczowy", FilamentMaterial.PETG, "#E2550F", 1510, 300, "Regał B, półka 2"));
        materials.save(filament("PLA złoty", FilamentMaterial.PLA, "#C9A227", 48, 300, "AMS P-06, slot 2"));
        Accessory ring = materials.save(new Accessory("Kółko do breloków 25 mm", "Akcesoria do breloków", amount(37), amount(50), "Szuflada C3"));
        Accessory chain = materials.save(new Accessory("Łańcuszek 10 cm", "Akcesoria do breloków", amount(220), amount(50), "Szuflada C3"));
        Accessory bag = materials.save(new Accessory("Woreczek 6×8 cm", "Opakowania", amount(500), amount(100), "Szuflada D1"));
        materials.save(new Accessory("Magnes neodymowy 6×3 mm", "Elementy montażowe", amount(120), amount(40), "Szuflada C1"));

        Product keyring = products.save(new Product("BRL-LOGO", "Brelok z logo", new BigDecimal("15.00"), amount(12), amount(10), "S1, półka 2"));
        Product planter = products.save(new Product("DON-SPI-M", "Doniczka Spiral M", new BigDecimal("39.00"), amount(14), amount(5), "S2, półka 4"));
        products.save(new Product("LMP-LOWPOLY", "Lampka Low-Poly", new BigDecimal("89.00"), amount(2), amount(3), "S3, półka 1"));
        products.save(new Product("ORG-BIURKO", "Organizer na biurko", new BigDecimal("59.00"), amount(0), amount(2), "S3, półka 2"));
        products.save(new Product("PDK-KUBEK", "Podstawka pod kubek", new BigDecimal("19.00"), amount(41), amount(10), "S1, półka 1"));

        Recipe keyringRecipe = new Recipe(keyring);
        keyringRecipe.addItem(plaBlack, new BigDecimal("9"));
        keyringRecipe.addItem(ring, BigDecimal.ONE);
        keyringRecipe.addItem(chain, BigDecimal.ONE);
        keyringRecipe.addItem(bag, BigDecimal.ONE);
        recipes.save(keyringRecipe);

        printers.save(new Printer("P-04", "X1 Carbon", ConnectionType.SIMULATED));
        printers.save(new Printer("P-01", "P1S", ConnectionType.SIMULATED));
        printers.save(new Printer("P-02", "P1S", ConnectionType.SIMULATED));

        CustomerOrder order = new CustomerOrder("W-2611-0001", "Tomasz Wiśniewski", "tomasz@example.com", "sprzedaz");
        order.addItem(planter, 2, null);
        order.addItem(keyring, 1, null);
        orders.save(order);
    }

    private void seedEmployees() {
        String hash = passwordEncoder.encode(properties.defaultPassword());
        employees.save(new Employee("wlasciciel", hash, "Właściciel Sklepu", Role.OWNER));
        employees.save(new Employee("kierownik", hash, "Kierownik Produkcji", Role.MANAGER));
        employees.save(new Employee("operator", hash, "Operator Druku", Role.OPERATOR));
        employees.save(new Employee("magazyn", hash, "Magazynier", Role.WAREHOUSE));
        employees.save(new Employee("sprzedaz", hash, "Sprzedawca", Role.SALES));
    }

    private static Filament filament(String name, FilamentMaterial material, String color, int grams, int minGrams, String location) {
        return new Filament(name, material, color, amount(grams), amount(minGrams), location);
    }

    private static BigDecimal amount(int value) {
        return BigDecimal.valueOf(value);
    }
}
