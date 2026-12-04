package com.ferrecotiza.seed;

import com.ferrecotiza.auth.AppUser;
import com.ferrecotiza.auth.AppUserRepository;
import com.ferrecotiza.customer.Customer;
import com.ferrecotiza.customer.CustomerRepository;
import com.ferrecotiza.product.Category;
import com.ferrecotiza.product.CategoryRepository;
import com.ferrecotiza.product.Product;
import com.ferrecotiza.product.ProductRepository;
import com.ferrecotiza.product.Unit;
import com.ferrecotiza.quotation.Quotation;
import com.ferrecotiza.quotation.QuotationCalculator;
import com.ferrecotiza.quotation.QuotationItem;
import com.ferrecotiza.quotation.QuotationRepository;
import com.ferrecotiza.stock.MovementReason;
import com.ferrecotiza.stock.MovementType;
import com.ferrecotiza.stock.StockService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Datos de ejemplo (100 % ficticios) para el primer arranque: usuario demo, ~44 productos de ferretería,
 * historial de movimientos, clientes y 8 cotizaciones en distintos estados.
 * Solo se ejecuta con APP_SEED_DEMO=true y si todavía no hay usuarios. Las fechas son relativas a "hoy"
 * para que el panel siempre muestre información reciente.
 */
@Component
@ConditionalOnProperty(name = "app.seed.demo", havingValue = "true")
public class DemoDataSeeder implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(DemoDataSeeder.class);

    private record P(String code, String name, String category, Unit unit, String cost, String price,
                     String min, String stock) {
    }

    private record Q(int customer, String status, int issuedDaysAgo, int acceptedDaysAgo, String notes,
                     String... items) {
    }

    private static final List<P> PRODUCTS = List.of(
            // Cemento y agregados
            new P("CEM-001", "Cemento Portland tipo I 42.5 kg", "Cemento y agregados", Unit.BAG, "26.50", "31.90", "40", "180"),
            new P("CEM-002", "Cemento Portland tipo V 42.5 kg", "Cemento y agregados", Unit.BAG, "28.00", "33.50", "30", "90"),
            new P("CEM-003", "Cal hidratada 18 kg", "Cemento y agregados", Unit.BAG, "11.00", "14.50", "15", "40"),
            new P("AGR-001", "Arena gruesa (saco 40 kg)", "Cemento y agregados", Unit.BAG, "3.80", "5.50", "50", "220"),
            new P("AGR-002", "Piedra chancada 1/2 pulg (saco 40 kg)", "Cemento y agregados", Unit.BAG, "4.50", "6.50", "50", "35"),
            // Fierro y acero
            new P("FIE-006", "Fierro corrugado 6 mm x 9 m", "Fierro y acero", Unit.UNIT, "9.80", "12.50", "50", "140"),
            new P("FIE-038", "Fierro corrugado 3/8 pulg x 9 m", "Fierro y acero", Unit.UNIT, "19.50", "24.90", "80", "260"),
            new P("FIE-012", "Fierro corrugado 1/2 pulg x 9 m", "Fierro y acero", Unit.UNIT, "34.00", "42.50", "60", "190"),
            new P("FIE-058", "Fierro corrugado 5/8 pulg x 9 m", "Fierro y acero", Unit.UNIT, "53.00", "65.00", "30", "14"),
            new P("ALA-016", "Alambre negro N° 16", "Fierro y acero", Unit.KG, "4.60", "6.20", "40", "120"),
            // Clavos y tornillos
            new P("CLA-002", "Clavo con cabeza 2 pulg", "Clavos y tornillos", Unit.KG, "4.80", "6.80", "30", "85"),
            new P("CLA-003", "Clavo con cabeza 3 pulg", "Clavos y tornillos", Unit.KG, "4.60", "6.50", "30", "70"),
            new P("CLA-025", "Clavo para calamina 2 1/2 pulg", "Clavos y tornillos", Unit.KG, "6.20", "8.50", "15", "9"),
            new P("TOR-001", "Tornillo drywall 6 x 1 pulg (x 100)", "Clavos y tornillos", Unit.BOX, "3.20", "5.00", "20", "75"),
            new P("TOR-002", "Tornillo autorroscante 8 x 1 1/2 pulg (x 100)", "Clavos y tornillos", Unit.BOX, "5.50", "8.50", "20", "60"),
            new P("TAR-001", "Taruga plástica 1/4 pulg con tornillo (bolsa x 50)", "Clavos y tornillos", Unit.BAG, "4.00", "6.50", "15", "48"),
            // Pinturas y acabados
            new P("PIN-001", "Pintura látex blanco mate", "Pinturas y acabados", Unit.GALLON, "38.00", "54.90", "12", "40"),
            new P("PIN-002", "Pintura látex marfil", "Pinturas y acabados", Unit.GALLON, "38.00", "54.90", "12", "25"),
            new P("PIN-004", "Thinner acrílico", "Pinturas y acabados", Unit.GALLON, "25.00", "36.00", "8", "6"),
            new P("PIN-005", "Imprimante para muros", "Pinturas y acabados", Unit.GALLON, "29.00", "42.00", "10", "20"),
            new P("BRO-001", "Brocha de cerda mixta 2 pulg", "Pinturas y acabados", Unit.UNIT, "3.50", "6.00", "12", "45"),
            new P("BRO-002", "Brocha de cerda mixta 4 pulg", "Pinturas y acabados", Unit.UNIT, "7.00", "11.90", "10", "30"),
            new P("PIN-006", "Pintura esmalte sintético negro (1/4 de galón)", "Pinturas y acabados", Unit.LITER, "17.50", "26.90", "6", "30"),
            new P("PIN-010", "Pintura látex exteriores (balde de 4 galones)", "Pinturas y acabados", Unit.BUCKET, "165.00", "229.90", "3", "9"),
            // Gasfitería y PVC
            new P("PVC-001", "Tubo PVC SAP 1/2 pulg x 5 m", "Gasfitería y PVC", Unit.UNIT, "7.80", "11.50", "20", "70"),
            new P("PVC-002", "Tubo PVC SAP 3/4 pulg x 5 m", "Gasfitería y PVC", Unit.UNIT, "10.50", "15.00", "20", "55"),
            new P("PVC-003", "Tubo PVC desagüe 4 pulg x 3 m", "Gasfitería y PVC", Unit.UNIT, "19.00", "27.50", "15", "40"),
            new P("PVC-010", "Pegamento para tubería PVC (1/4 de galón)", "Gasfitería y PVC", Unit.UNIT, "14.00", "21.00", "8", "24"),
            new P("GRI-001", "Grifo de lavadero cromado 1/2 pulg", "Gasfitería y PVC", Unit.UNIT, "12.00", "21.90", "6", "18"),
            // Electricidad e iluminación
            new P("CAB-014", "Cable THW 14 AWG", "Electricidad e iluminación", Unit.METER, "1.60", "2.40", "100", "450"),
            new P("CAB-012", "Cable THW 12 AWG", "Electricidad e iluminación", Unit.METER, "2.40", "3.60", "100", "320"),
            new P("FOC-009", "Foco LED 9 W luz blanca", "Electricidad e iluminación", Unit.UNIT, "3.50", "6.50", "40", "120"),
            new P("FOC-012", "Foco LED 12 W luz cálida", "Electricidad e iluminación", Unit.UNIT, "5.00", "8.90", "30", "35"),
            new P("INT-001", "Interruptor simple empotrable", "Electricidad e iluminación", Unit.UNIT, "3.20", "5.90", "20", "60"),
            new P("TAB-001", "Cinta aislante 3/4 pulg x 10 m", "Electricidad e iluminación", Unit.UNIT, "1.80", "3.50", "25", "80"),
            new P("ELE-020", "Cinta autofusionable (rollo de 3 m)", "Electricidad e iluminación", Unit.ROLL, "6.00", "10.90", "10", "28"),
            // Herramientas
            new P("HER-001", "Martillo de uña 16 oz", "Herramientas", Unit.UNIT, "18.00", "29.90", "6", "14"),
            new P("HER-002", "Alicate universal 8 pulg", "Herramientas", Unit.UNIT, "16.00", "27.90", "6", "12"),
            new P("HER-004", "Cinta métrica 5 m", "Herramientas", Unit.UNIT, "8.00", "14.90", "8", "22"),
            new P("HER-006", "Taladro percutor 1/2 pulg 650 W", "Herramientas", Unit.UNIT, "160.00", "229.00", "2", "4"),
            new P("HER-007", "Disco de corte para metal 4 1/2 pulg", "Herramientas", Unit.UNIT, "2.80", "5.50", "30", "90"),
            new P("HER-008", "Pala tipo cuchara con mango", "Herramientas", Unit.UNIT, "25.00", "39.90", "5", "16"),
            // Seguridad y cerrajería
            new P("SEG-001", "Candado de bronce 40 mm", "Seguridad y cerrajería", Unit.UNIT, "12.00", "21.90", "8", "22"),
            new P("SEG-002", "Candado de acero 50 mm", "Seguridad y cerrajería", Unit.UNIT, "18.00", "32.90", "6", "14"),
            new P("SEG-003", "Cerradura de embutir para puerta", "Seguridad y cerrajería", Unit.UNIT, "45.00", "74.90", "4", "3"),
            new P("SEG-004", "Casco de seguridad blanco", "Seguridad y cerrajería", Unit.UNIT, "7.00", "13.90", "10", "40"),
            new P("SEG-005", "Guantes de cuero", "Seguridad y cerrajería", Unit.PAIR, "6.00", "11.90", "12", "50"));

    private static final List<String[]> CUSTOMERS = List.of(
            new String[]{"Constructora Los Andes S.A.C.", "987000101"},
            new String[]{"Juan Pérez Huamán", "987000102"},
            new String[]{"Inmobiliaria Horizonte E.I.R.L.", "987000103"},
            new String[]{"María Flores Quispe", "987000104"},
            new String[]{"Carpintería Don Lucho", "987000105"},
            new String[]{"Edificaciones del Sur S.A.C.", "987000106"});

    /** Movimientos extra para que el historial no sea solo "stock inicial": código, tipo, cantidad, motivo, días atrás. */
    private static final List<Object[]> HISTORY = List.of(
            new Object[]{"CEM-002", MovementType.OUT, "12", MovementReason.DIRECT_SALE, 12},
            new Object[]{"CEM-002", MovementType.IN, "30", MovementReason.PURCHASE, 20},
            new Object[]{"AGR-001", MovementType.OUT, "40", MovementReason.DIRECT_SALE, 8},
            new Object[]{"FIE-038", MovementType.IN, "100", MovementReason.PURCHASE, 15},
            new Object[]{"FIE-006", MovementType.OUT, "20", MovementReason.DIRECT_SALE, 11},
            new Object[]{"CAB-014", MovementType.OUT, "60", MovementReason.DIRECT_SALE, 7},
            new Object[]{"FOC-009", MovementType.IN, "48", MovementReason.PURCHASE, 14},
            new Object[]{"FOC-009", MovementType.OUT, "6", MovementReason.DAMAGE, 4},
            new Object[]{"BRO-001", MovementType.OUT, "5", MovementReason.DIRECT_SALE, 6},
            new Object[]{"PVC-001", MovementType.IN, "40", MovementReason.PURCHASE, 18},
            new Object[]{"HER-007", MovementType.OUT, "15", MovementReason.DIRECT_SALE, 3},
            new Object[]{"SEG-004", MovementType.OUT, "4", MovementReason.ADJUSTMENT_OUT, 9},
            new Object[]{"TOR-001", MovementType.IN, "25", MovementReason.PURCHASE, 10},
            new Object[]{"INT-001", MovementType.OUT, "8", MovementReason.DIRECT_SALE, 5});

    /** De la más antigua a la más reciente, para que los correlativos sigan el orden cronológico. */
    private static final List<Q> QUOTATIONS = List.of(
            new Q(3, "SENT", 10, 0, "Cotización vencida: pendiente de respuesta del cliente.",
                    "SEG-001:6:", "SEG-002:3:", "SEG-004:10:5", "SEG-005:10:"),
            new Q(1, "ACCEPTED", 9, 8, "Entrega en tienda.",
                    "CLA-002:10:", "CLA-003:8:", "TOR-001:6:", "TAR-001:4:", "HER-001:2:"),
            new Q(1, "REJECTED", 6, 0, "El cliente encontró un precio menor.",
                    "PVC-001:30:", "PVC-002:20:", "PVC-003:10:", "GRI-001:4:"),
            new Q(2, "ACCEPTED", 5, 4, "Retiro en tienda, pago con transferencia.",
                    "PIN-001:12:8", "PIN-005:8:", "BRO-001:10:", "BRO-002:6:"),
            new Q(0, "ACCEPTED", 2, 2, "Entrega en obra: Jr. Los Pinos 450. Pago contra entrega.",
                    "CEM-001:60:5", "FIE-012:40:", "FIE-038:50:", "ALA-016:15:"),
            new Q(5, "SENT", 1, 0, "Incluye flete a obra dentro de Lima.",
                    "CEM-001:30:", "AGR-001:80:", "AGR-002:30:", "CEM-003:10:"),
            new Q(4, "DRAFT", 0, 0, "Pendiente confirmar modelo de taladro.",
                    "HER-006:1:", "HER-007:20:", "HER-008:2:"),
            new Q(0, "DRAFT", 0, 0, null,
                    "CAB-014:200:", "CAB-012:100:", "FOC-009:30:5", "INT-001:15:"));

    private final AppUserRepository users;
    private final PasswordEncoder encoder;
    private final CategoryRepository categories;
    private final ProductRepository products;
    private final CustomerRepository customers;
    private final QuotationRepository quotations;
    private final StockService stock;
    private final Clock clock;

    public DemoDataSeeder(AppUserRepository users, PasswordEncoder encoder, CategoryRepository categories,
                          ProductRepository products, CustomerRepository customers,
                          QuotationRepository quotations, StockService stock, Clock clock) {
        this.users = users;
        this.encoder = encoder;
        this.categories = categories;
        this.products = products;
        this.customers = customers;
        this.quotations = quotations;
        this.stock = stock;
        this.clock = clock;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (users.count() > 0) {
            return;
        }
        AppUser admin = users.save(new AppUser("admin@demo.com", encoder.encode("demo1234"), "Administrador Demo"));
        Instant now = clock.instant();

        Map<String, Category> categoryByName = new HashMap<>();
        categories.findAll().forEach(c -> categoryByName.put(c.getName(), c));

        Map<String, Product> byCode = new HashMap<>();
        for (P p : PRODUCTS) {
            Product product = products.save(new Product(p.code(), p.name(), categoryByName.get(p.category()),
                    p.unit(), new BigDecimal(p.cost()), new BigDecimal(p.price()), new BigDecimal(p.min())));
            byCode.put(p.code(), product);
            stock.apply(product, MovementType.IN, new BigDecimal(p.stock()), MovementReason.INITIAL,
                    "Inventario inicial", null, null, now.minus(Duration.ofDays(35)), admin);
        }
        for (Object[] h : HISTORY) {
            stock.apply(byCode.get((String) h[0]), (MovementType) h[1], new BigDecimal((String) h[2]),
                    (MovementReason) h[3], null, null, null, now.minus(Duration.ofDays((Integer) h[4])), admin);
        }

        List<Customer> savedCustomers = new ArrayList<>();
        for (String[] c : CUSTOMERS) {
            savedCustomers.add(customers.save(new Customer(c[0], c[1])));
        }
        for (Q q : QUOTATIONS) {
            createQuotation(q, savedCustomers.get(q.customer()), byCode, admin, now);
        }
        log.info("Datos de ejemplo cargados: {} productos, {} clientes, {} cotizaciones. Usuario demo: admin@demo.com",
                PRODUCTS.size(), CUSTOMERS.size(), QUOTATIONS.size());
    }

    private void createQuotation(Q def, Customer customer, Map<String, Product> byCode, AppUser admin, Instant now) {
        LocalDate issued = LocalDate.now(clock).minusDays(def.issuedDaysAgo());
        Quotation quotation = new Quotation("COT-%04d".formatted(quotations.nextNumber()), customer, issued, def.notes());

        List<QuotationCalculator.Line> lines = new ArrayList<>();
        List<Object[]> parsed = new ArrayList<>();
        for (String item : def.items()) {
            String[] parts = item.split(":", -1);
            Product product = byCode.get(parts[0]);
            BigDecimal qty = new BigDecimal(parts[1]);
            BigDecimal discount = parts[2].isEmpty() ? BigDecimal.ZERO : new BigDecimal(parts[2]);
            parsed.add(new Object[]{product, qty, discount});
            lines.add(new QuotationCalculator.Line(product.getSalePrice(), qty, discount));
        }
        QuotationCalculator.Result totals = QuotationCalculator.calculate(lines);
        List<QuotationItem> items = new ArrayList<>();
        for (int i = 0; i < parsed.size(); i++) {
            Object[] p = parsed.get(i);
            items.add(new QuotationItem((Product) p[0], (BigDecimal) p[1], (BigDecimal) p[2], totals.lineTotals().get(i)));
        }
        quotation.rewrite(customer, def.notes(), items, totals);
        quotation = quotations.saveAndFlush(quotation);

        switch (def.status()) {
            case "SENT" -> quotation.markSent();
            case "REJECTED" -> {
                quotation.markSent();
                quotation.markRejected();
            }
            case "ACCEPTED" -> {
                quotation.markSent();
                Instant acceptedAt = acceptedInstant(now, def.acceptedDaysAgo());
                for (QuotationItem item : quotation.getItems()) {
                    stock.apply(item.getProduct(), MovementType.OUT, item.getQuantity(),
                            MovementReason.QUOTATION_ACCEPTED, "Cotización " + quotation.getNumber(),
                            "QUOTATION", quotation.getId(), acceptedAt, admin);
                }
                quotation.markAccepted(acceptedAt);
            }
            default -> { /* DRAFT */ }
        }
        quotations.save(quotation);
    }

    /** Aceptadas dentro del mes en curso, para que "ventas del mes" del panel muestre cifras reales. */
    private Instant acceptedInstant(Instant now, int daysAgo) {
        ZonedDateTime monthStart = ZonedDateTime.now(clock).toLocalDate().withDayOfMonth(1).atStartOfDay(clock.getZone());
        Instant candidate = now.minus(Duration.ofDays(daysAgo)).minus(Duration.ofHours(3));
        Instant earliest = monthStart.toInstant().plus(Duration.ofHours(8));
        Instant latest = now.minus(Duration.ofMinutes(1));
        Instant result = candidate.isBefore(earliest) ? earliest : candidate;
        return result.isAfter(latest) ? latest : result;
    }
}
