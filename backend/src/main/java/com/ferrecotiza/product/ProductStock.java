package com.ferrecotiza.product;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import org.hibernate.annotations.Immutable;

import java.math.BigDecimal;

/** Vista de solo lectura con el stock actual, calculado desde los movimientos. */
@Entity
@Immutable
@Table(name = "product_stock")
public class ProductStock {

    @Id
    @Column(name = "product_id")
    private Long productId;

    @Column(name = "current_stock")
    private BigDecimal currentStock;

    protected ProductStock() {
    }

    public Long getProductId() { return productId; }
    public BigDecimal getCurrentStock() { return currentStock; }
}
