package com.ferrecotiza.stock;

import com.ferrecotiza.auth.AppUser;
import com.ferrecotiza.auth.AppUserRepository;
import com.ferrecotiza.common.ConflictException;
import com.ferrecotiza.common.InvalidRequestException;
import com.ferrecotiza.common.NotFoundException;
import com.ferrecotiza.product.Product;
import com.ferrecotiza.product.ProductRepository;
import com.ferrecotiza.stock.StockDtos.MovementRequest;
import com.ferrecotiza.stock.StockDtos.MovementResponse;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Reglas de stock. El stock actual nunca se guarda: se obtiene sumando movimientos.
 * Cada salida bloquea la fila del producto para que dos operaciones simultáneas
 * no puedan dejar el stock en negativo.
 */
@Service
public class StockService {

    private static final Duration FUTURE_TOLERANCE = Duration.ofMinutes(5);

    private final StockMovementRepository movements;
    private final ProductRepository products;
    private final AppUserRepository users;
    private final Clock clock;

    public StockService(StockMovementRepository movements, ProductRepository products,
                        AppUserRepository users, Clock clock) {
        this.movements = movements;
        this.products = products;
        this.users = users;
        this.clock = clock;
    }

    /** Movimiento manual (entrada o salida) registrado por un usuario. */
    @Transactional
    public MovementResponse register(MovementRequest request, String userEmail) {
        validate(request);
        Product product = products.findActiveForUpdate(request.productId())
                .orElseThrow(() -> new NotFoundException("El producto no existe"));
        requireWholeIfNeeded(product, request.quantity(), "quantity");
        Instant when = request.occurredAt() != null ? request.occurredAt() : clock.instant();
        String note = request.note() == null || request.note().isBlank() ? null : request.note().trim();
        StockMovement saved = apply(product, request.type(), request.quantity(), request.reason(), note,
                null, null, when, findUser(userEmail));
        return toResponse(saved);
    }

    /** Stock inicial al crear un producto. */
    @Transactional
    public void registerInitial(Product product, BigDecimal quantity, String userEmail) {
        if (quantity == null || quantity.signum() <= 0) {
            return;
        }
        requireWholeIfNeeded(product, quantity, "initialStock");
        apply(product, MovementType.IN, quantity, MovementReason.INITIAL, null, null, null,
                clock.instant(), findUser(userEmail));
    }

    /**
     * Aplica un movimiento sobre un producto ya bloqueado. Las salidas fallan con 409
     * si el stock disponible no alcanza.
     */
    public StockMovement apply(Product lockedProduct, MovementType type, BigDecimal quantity, MovementReason reason,
                        String note, String referenceType, Long referenceId, Instant when, AppUser user) {
        if (type == MovementType.OUT) {
            BigDecimal available = movements.currentStock(lockedProduct.getId());
            if (available.compareTo(quantity) < 0) {
                throw new ConflictException("Stock insuficiente de " + lockedProduct.getName()
                        + ": disponible " + available.stripTrailingZeros().toPlainString()
                        + ", solicitado " + quantity.stripTrailingZeros().toPlainString(), "quantity");
            }
        }
        return movements.saveAndFlush(new StockMovement(lockedProduct, type, quantity, reason, note,
                referenceType, referenceId, when, user));
    }

    /** Stock disponible hoy (entradas − salidas). */
    @Transactional(readOnly = true)
    public BigDecimal available(Long productId) {
        return movements.currentStock(productId);
    }

    @Transactional(readOnly = true)
    public Page<MovementResponse> list(Long productId, MovementType type, LocalDate from, LocalDate to,
                                       Pageable pageable) {
        Specification<StockMovement> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (productId != null) {
                predicates.add(cb.equal(root.get("product").get("id"), productId));
            }
            if (type != null) {
                predicates.add(cb.equal(root.get("type"), type));
            }
            if (from != null) {
                predicates.add(cb.greaterThanOrEqualTo(root.get("occurredAt"),
                        from.atStartOfDay(clock.getZone()).toInstant()));
            }
            if (to != null) {
                predicates.add(cb.lessThan(root.get("occurredAt"),
                        to.plusDays(1).atStartOfDay(clock.getZone()).toInstant()));
            }
            return cb.and(predicates.toArray(Predicate[]::new));
        };
        return movements.findAll(spec, pageable).map(this::toResponse);
    }

    private static void requireWholeIfNeeded(Product product, BigDecimal quantity, String field) {
        if (!product.getUnit().accepts(quantity)) {
            throw new InvalidRequestException(field, "«" + product.getName()
                    + "» solo admite cantidades enteras (no se vende fraccionado)");
        }
    }

    private void validate(MovementRequest request) {
        if (request.type() != null && request.reason() != null
                && !MovementReason.manualFor(request.type()).contains(request.reason())) {
            throw new InvalidRequestException("reason", "El motivo no corresponde a una "
                    + (request.type() == MovementType.IN ? "entrada" : "salida"));
        }
        if (request.occurredAt() != null && request.occurredAt().isAfter(clock.instant().plus(FUTURE_TOLERANCE))) {
            throw new InvalidRequestException("occurredAt", "La fecha no puede estar en el futuro");
        }
    }

    private AppUser findUser(String email) {
        return email == null ? null : users.findByEmailIgnoreCase(email).orElse(null);
    }

    private MovementResponse toResponse(StockMovement m) {
        Product p = m.getProduct();
        return new MovementResponse(m.getId(), p.getId(), p.getCode(), p.getName(), p.getUnit().name(),
                m.getType(), m.getQuantity(), m.getReason(), m.getNote(), m.getReferenceType(),
                m.getReferenceId(), m.getOccurredAt(), m.getCreatedBy() == null ? null : m.getCreatedBy().getName());
    }
}
