package com.ferrecotiza.quotation;

import com.ferrecotiza.product.Product;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.math.BigDecimal;

/** Línea de cotización. Guarda nombre, unidad y precio al momento de cotizar. */
@Entity
@Table(name = "quotation_items")
public class QuotationItem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "quotation_id")
    private Quotation quotation;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "product_id")
    private Product product;

    @Column(name = "product_name", nullable = false)
    private String productName;

    @Column(nullable = false)
    private String unit;

    @Column(name = "unit_price", nullable = false)
    private BigDecimal unitPrice;

    @Column(nullable = false)
    private BigDecimal quantity;

    @Column(name = "discount_pct", nullable = false)
    private BigDecimal discountPct;

    @Column(name = "line_total", nullable = false)
    private BigDecimal lineTotal;

    protected QuotationItem() {
    }

    public QuotationItem(Product product, BigDecimal quantity, BigDecimal discountPct, BigDecimal lineTotal) {
        this.product = product;
        this.productName = product.getName();
        this.unit = product.getUnit().name();
        this.unitPrice = product.getSalePrice();
        this.quantity = quantity;
        this.discountPct = discountPct;
        this.lineTotal = lineTotal;
    }

    void attach(Quotation quotation) {
        this.quotation = quotation;
    }

    public Long getId() { return id; }
    public Product getProduct() { return product; }
    public String getProductName() { return productName; }
    public String getUnit() { return unit; }
    public BigDecimal getUnitPrice() { return unitPrice; }
    public BigDecimal getQuantity() { return quantity; }
    public BigDecimal getDiscountPct() { return discountPct; }
    public BigDecimal getLineTotal() { return lineTotal; }
}
