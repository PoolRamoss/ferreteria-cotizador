package com.ferrecotiza.quotation;

import com.ferrecotiza.common.ConflictException;
import com.ferrecotiza.customer.Customer;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "quotations")
public class Quotation {

    public static final int VALIDITY_DAYS = 7;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private String number;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "customer_id")
    private Customer customer;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private QuotationStatus status = QuotationStatus.DRAFT;

    @Column(name = "issued_at", nullable = false)
    private LocalDate issuedAt;

    @Column(name = "valid_until", nullable = false)
    private LocalDate validUntil;

    private String notes;

    @Column(nullable = false)
    private BigDecimal subtotal;

    @Column(nullable = false)
    private BigDecimal igv;

    @Column(nullable = false)
    private BigDecimal total;

    @Column(name = "accepted_at")
    private Instant acceptedAt;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @OneToMany(mappedBy = "quotation", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("id ASC")
    private List<QuotationItem> items = new ArrayList<>();

    protected Quotation() {
    }

    public Quotation(String number, Customer customer, LocalDate issuedAt, String notes) {
        this.number = number;
        this.customer = customer;
        this.issuedAt = issuedAt;
        this.validUntil = issuedAt.plusDays(VALIDITY_DAYS);
        this.notes = notes;
    }

    /** Reemplaza cliente, notas, líneas y totales (solo permitido en borrador). */
    public void rewrite(Customer customer, String notes, List<QuotationItem> newItems,
                        QuotationCalculator.Result totals) {
        if (!status.canEdit()) {
            throw new ConflictException("Solo se puede editar una cotización en borrador (estado actual: "
                    + status.label() + ")");
        }
        this.customer = customer;
        this.notes = notes;
        this.items.clear();
        newItems.forEach(item -> {
            item.attach(this);
            this.items.add(item);
        });
        this.subtotal = totals.subtotal();
        this.igv = totals.igv();
        this.total = totals.total();
    }

    /** Borrador -> enviada. Reenviar una cotización ya enviada no cambia nada. */
    public void markSent() {
        if (status == QuotationStatus.SENT) {
            return;
        }
        if (status != QuotationStatus.DRAFT) {
            throw new ConflictException("No se puede enviar una cotización " + status.label());
        }
        status = QuotationStatus.SENT;
    }

    public void markAccepted(Instant when) {
        ensureCanDecide("aceptar");
        status = QuotationStatus.ACCEPTED;
        acceptedAt = when;
    }

    public void markRejected() {
        ensureCanDecide("rechazar");
        status = QuotationStatus.REJECTED;
    }

    public void ensureCanDecide(String action) {
        if (!status.canDecide()) {
            throw new ConflictException("No se puede " + action + " una cotización " + status.label()
                    + ". Solo se pueden " + action + " las cotizaciones en borrador o enviadas.");
        }
    }

    public boolean isExpired(LocalDate today) {
        return status.isPending() && validUntil.isBefore(today);
    }

    @PrePersist
    void onCreate() {
        createdAt = Instant.now();
        updatedAt = createdAt;
    }

    @PreUpdate
    void onUpdate() {
        updatedAt = Instant.now();
    }

    public Long getId() { return id; }
    public String getNumber() { return number; }
    public Customer getCustomer() { return customer; }
    public QuotationStatus getStatus() { return status; }
    public LocalDate getIssuedAt() { return issuedAt; }
    public LocalDate getValidUntil() { return validUntil; }
    public String getNotes() { return notes; }
    public BigDecimal getSubtotal() { return subtotal; }
    public BigDecimal getIgv() { return igv; }
    public BigDecimal getTotal() { return total; }
    public Instant getAcceptedAt() { return acceptedAt; }
    public List<QuotationItem> getItems() { return items; }
}
