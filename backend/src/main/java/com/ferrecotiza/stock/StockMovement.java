package com.ferrecotiza.stock;

import com.ferrecotiza.auth.AppUser;
import com.ferrecotiza.product.Product;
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
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "stock_movements")
public class StockMovement {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "product_id")
    private Product product;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private MovementType type;

    @Column(nullable = false)
    private BigDecimal quantity;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private MovementReason reason;

    private String note;

    @Column(name = "reference_type")
    private String referenceType;

    @Column(name = "reference_id")
    private Long referenceId;

    @Column(name = "occurred_at", nullable = false)
    private Instant occurredAt;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "created_by")
    private AppUser createdBy;

    protected StockMovement() {
    }

    public StockMovement(Product product, MovementType type, BigDecimal quantity, MovementReason reason,
                         String note, String referenceType, Long referenceId, Instant occurredAt, AppUser createdBy) {
        this.product = product;
        this.type = type;
        this.quantity = quantity;
        this.reason = reason;
        this.note = note;
        this.referenceType = referenceType;
        this.referenceId = referenceId;
        this.occurredAt = occurredAt;
        this.createdBy = createdBy;
    }

    public Long getId() { return id; }
    public Product getProduct() { return product; }
    public MovementType getType() { return type; }
    public BigDecimal getQuantity() { return quantity; }
    public MovementReason getReason() { return reason; }
    public String getNote() { return note; }
    public String getReferenceType() { return referenceType; }
    public Long getReferenceId() { return referenceId; }
    public Instant getOccurredAt() { return occurredAt; }
    public AppUser getCreatedBy() { return createdBy; }
}
