package com.ferrecotiza.quotation;

import com.ferrecotiza.auth.AppUser;
import com.ferrecotiza.auth.AppUserRepository;
import com.ferrecotiza.common.ConflictException;
import com.ferrecotiza.common.InvalidRequestException;
import com.ferrecotiza.common.NotFoundException;
import com.ferrecotiza.customer.Customer;
import com.ferrecotiza.customer.CustomerRepository;
import com.ferrecotiza.product.Product;
import com.ferrecotiza.product.ProductRepository;
import com.ferrecotiza.quotation.QuotationDtos.ItemRequest;
import com.ferrecotiza.quotation.QuotationDtos.ItemResponse;
import com.ferrecotiza.quotation.QuotationDtos.QuotationDetail;
import com.ferrecotiza.quotation.QuotationDtos.QuotationRequest;
import com.ferrecotiza.quotation.QuotationDtos.QuotationSummary;
import com.ferrecotiza.stock.MovementReason;
import com.ferrecotiza.stock.MovementType;
import com.ferrecotiza.stock.StockService;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class QuotationService {

    private final QuotationRepository quotations;
    private final CustomerRepository customers;
    private final ProductRepository products;
    private final AppUserRepository users;
    private final StockService stock;
    private final Clock clock;

    public QuotationService(QuotationRepository quotations, CustomerRepository customers,
                            ProductRepository products, AppUserRepository users,
                            StockService stock, Clock clock) {
        this.quotations = quotations;
        this.customers = customers;
        this.products = products;
        this.users = users;
        this.stock = stock;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public Page<QuotationSummary> list(QuotationStatus status, String text, Pageable pageable) {
        Specification<Quotation> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (status != null) {
                predicates.add(cb.equal(root.get("status"), status));
            }
            if (text != null && !text.isBlank()) {
                String pattern = "%" + text.trim().toLowerCase().replace("%", "\\%").replace("_", "\\_") + "%";
                predicates.add(cb.or(
                        cb.like(cb.lower(root.get("number")), pattern, '\\'),
                        cb.like(cb.lower(root.get("customer").get("name")), pattern, '\\')));
            }
            return cb.and(predicates.toArray(Predicate[]::new));
        };
        LocalDate today = today();
        return quotations.findAll(spec, pageable).map(q -> toSummary(q, today));
    }

    @Transactional(readOnly = true)
    public QuotationDetail get(Long id) {
        return toDetail(find(id));
    }

    @Transactional
    public QuotationDetail create(QuotationRequest request) {
        Customer customer = findCustomer(request.customerId());
        Quotation quotation = new Quotation(nextNumber(), customer, today(), clean(request.notes()));
        applyContent(quotation, customer, request);
        return toDetail(quotations.saveAndFlush(quotation));
    }

    @Transactional
    public QuotationDetail update(Long id, QuotationRequest request) {
        Quotation quotation = quotations.findByIdForUpdate(id)
                .orElseThrow(() -> new NotFoundException("La cotización no existe"));
        applyContent(quotation, findCustomer(request.customerId()), request);
        return toDetail(quotations.saveAndFlush(quotation));
    }

    @Transactional
    public void delete(Long id) {
        Quotation quotation = find(id);
        if (!quotation.getStatus().canEdit()) {
            throw new ConflictException("Solo se puede eliminar una cotización en borrador");
        }
        quotations.delete(quotation);
    }

    @Transactional
    public QuotationDetail send(Long id) {
        Quotation quotation = quotations.findByIdForUpdate(id)
                .orElseThrow(() -> new NotFoundException("La cotización no existe"));
        quotation.markSent();
        return toDetail(quotation);
    }

    @Transactional
    public QuotationDetail reject(Long id) {
        Quotation quotation = quotations.findByIdForUpdate(id)
                .orElseThrow(() -> new NotFoundException("La cotización no existe"));
        quotation.markRejected();
        return toDetail(quotation);
    }

    /**
     * Acepta la cotización y descuenta el stock de todas sus líneas en una sola transacción:
     * si falta stock en cualquiera, no cambia nada.
     */
    @Transactional
    public QuotationDetail accept(Long id, String userEmail) {
        Quotation quotation = quotations.findByIdForUpdate(id)
                .orElseThrow(() -> new NotFoundException("La cotización no existe"));
        quotation.ensureCanDecide("aceptar");

        List<Long> productIds = quotation.getItems().stream().map(i -> i.getProduct().getId()).sorted().toList();
        // Se bloquean en orden de id para que aceptaciones concurrentes no se bloqueen entre sí.
        Map<Long, Product> locked = products.findAllByIdInForUpdate(productIds).stream()
                .collect(Collectors.toMap(Product::getId, Function.identity()));

        List<String> shortages = new ArrayList<>();
        for (QuotationItem item : quotation.getItems()) {
            BigDecimal available = stock.available(item.getProduct().getId());
            if (available.compareTo(item.getQuantity()) < 0) {
                shortages.add(item.getProductName() + " (disponible " + plain(available)
                        + ", solicitado " + plain(item.getQuantity()) + ")");
            }
        }
        if (!shortages.isEmpty()) {
            throw new ConflictException("Stock insuficiente para aceptar la cotización: "
                    + String.join("; ", shortages));
        }

        Instant now = clock.instant();
        AppUser user = userEmail == null ? null : users.findByEmailIgnoreCase(userEmail).orElse(null);
        for (QuotationItem item : quotation.getItems()) {
            stock.apply(locked.get(item.getProduct().getId()), MovementType.OUT, item.getQuantity(),
                    MovementReason.QUOTATION_ACCEPTED, "Cotización " + quotation.getNumber(),
                    "QUOTATION", quotation.getId(), now, user);
        }
        quotation.markAccepted(now);
        return toDetail(quotation);
    }

    // ---- internos ----

    private void applyContent(Quotation quotation, Customer customer, QuotationRequest request) {
        List<ItemRequest> requested = request.items();
        Set<Long> ids = new HashSet<>();
        for (ItemRequest item : requested) {
            if (!ids.add(item.productId())) {
                throw new InvalidRequestException("items", "Hay productos repetidos en la cotización");
            }
        }
        Map<Long, Product> byId = products.findAllById(ids).stream()
                .filter(Product::isActive)
                .collect(Collectors.toMap(Product::getId, Function.identity()));
        for (Long id : ids) {
            if (!byId.containsKey(id)) {
                throw new InvalidRequestException("items", "Uno de los productos no existe o fue dado de baja");
            }
        }

        for (ItemRequest item : requested) {
            Product product = byId.get(item.productId());
            if (!product.getUnit().accepts(item.quantity())) {
                throw new InvalidRequestException("items", "«" + product.getName()
                        + "» solo admite cantidades enteras (no se vende fraccionado)");
            }
        }

        List<QuotationCalculator.Line> lines = new ArrayList<>();
        for (ItemRequest item : requested) {
            lines.add(new QuotationCalculator.Line(byId.get(item.productId()).getSalePrice(),
                    item.quantity(), discount(item)));
        }
        QuotationCalculator.Result totals = QuotationCalculator.calculate(lines);

        List<QuotationItem> items = new ArrayList<>();
        for (int i = 0; i < requested.size(); i++) {
            ItemRequest item = requested.get(i);
            items.add(new QuotationItem(byId.get(item.productId()), item.quantity(), discount(item),
                    totals.lineTotals().get(i)));
        }
        quotation.rewrite(customer, clean(request.notes()), items, totals);
    }

    private static BigDecimal discount(ItemRequest item) {
        return item.discountPct() == null ? BigDecimal.ZERO : item.discountPct();
    }

    private String nextNumber() {
        return "COT-%04d".formatted(quotations.nextNumber());
    }

    private Quotation find(Long id) {
        return quotations.findById(id).orElseThrow(() -> new NotFoundException("La cotización no existe"));
    }

    private Customer findCustomer(Long id) {
        return customers.findById(id)
                .orElseThrow(() -> new InvalidRequestException("customerId", "El cliente seleccionado no existe"));
    }

    private LocalDate today() {
        return LocalDate.now(clock);
    }

    private static String clean(String text) {
        return text == null || text.isBlank() ? null : text.trim();
    }

    private static String plain(BigDecimal value) {
        return value.stripTrailingZeros().toPlainString();
    }

    public QuotationSummary toSummary(Quotation q, LocalDate today) {
        return new QuotationSummary(q.getId(), q.getNumber(), q.getStatus(), q.getCustomer().getId(),
                q.getCustomer().getName(), q.getCustomer().getPhone(), q.getIssuedAt(), q.getValidUntil(),
                q.isExpired(today), q.getTotal());
    }

    QuotationDetail toDetail(Quotation q) {
        List<ItemResponse> items = q.getItems().stream()
                .map(i -> new ItemResponse(i.getId(), i.getProduct().getId(), i.getProductName(), i.getUnit(),
                        i.getUnitPrice(), i.getQuantity(), i.getDiscountPct(), i.getLineTotal()))
                .toList();
        return new QuotationDetail(q.getId(), q.getNumber(), q.getStatus(), q.getCustomer().getId(),
                q.getCustomer().getName(), q.getCustomer().getPhone(), q.getIssuedAt(), q.getValidUntil(),
                q.isExpired(today()), q.getNotes(), items, q.getSubtotal(), QuotationCalculator.IGV_RATE,
                q.getIgv(), q.getTotal(), q.getAcceptedAt());
    }
}
