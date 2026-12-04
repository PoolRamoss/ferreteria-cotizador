package com.ferrecotiza.product;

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
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "products")
public class Product {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private String code;

    @Column(nullable = false)
    private String name;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "category_id")
    private Category category;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Unit unit;

    @Column(nullable = false)
    private BigDecimal cost;

    @Column(name = "sale_price", nullable = false)
    private BigDecimal salePrice;

    @Column(name = "min_stock", nullable = false)
    private BigDecimal minStock;

    @Column(nullable = false)
    private boolean active = true;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected Product() {
    }

    public Product(String code, String name, Category category, Unit unit,
                   BigDecimal cost, BigDecimal salePrice, BigDecimal minStock) {
        update(code, name, category, unit, cost, salePrice, minStock);
    }

    public void update(String code, String name, Category category, Unit unit,
                       BigDecimal cost, BigDecimal salePrice, BigDecimal minStock) {
        this.code = code;
        this.name = name;
        this.category = category;
        this.unit = unit;
        this.cost = cost;
        this.salePrice = salePrice;
        this.minStock = minStock;
    }

    public void deactivate() {
        this.active = false;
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
    public String getCode() { return code; }
    public String getName() { return name; }
    public Category getCategory() { return category; }
    public Unit getUnit() { return unit; }
    public BigDecimal getCost() { return cost; }
    public BigDecimal getSalePrice() { return salePrice; }
    public BigDecimal getMinStock() { return minStock; }
    public boolean isActive() { return active; }
}
