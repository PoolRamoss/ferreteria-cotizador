package com.ferrecotiza.product;

import jakarta.persistence.criteria.Subquery;
import org.springframework.data.jpa.domain.Specification;

import java.math.BigDecimal;

final class ProductSpecifications {

    private ProductSpecifications() {
    }

    static Specification<Product> active() {
        return (root, query, cb) -> cb.isTrue(root.get("active"));
    }

    static Specification<Product> matches(String text) {
        if (text == null || text.isBlank()) {
            return null;
        }
        String pattern = "%" + text.trim().toLowerCase().replace("%", "\\%").replace("_", "\\_") + "%";
        return (root, query, cb) -> cb.or(
                cb.like(cb.lower(root.get("name")), pattern, '\\'),
                cb.like(cb.lower(root.get("code")), pattern, '\\'));
    }

    static Specification<Product> inCategory(Long categoryId) {
        if (categoryId == null) {
            return null;
        }
        return (root, query, cb) -> cb.equal(root.get("category").get("id"), categoryId);
    }

    /** Stock actual menor o igual al mínimo, según la vista product_stock. */
    static Specification<Product> lowStock() {
        return (root, query, cb) -> {
            Subquery<Long> sub = query.subquery(Long.class);
            var stock = sub.from(ProductStock.class);
            sub.select(stock.<Long>get("productId")).where(
                    cb.equal(stock.get("productId"), root.get("id")),
                    cb.lessThanOrEqualTo(stock.<BigDecimal>get("currentStock"), root.<BigDecimal>get("minStock")));
            return cb.exists(sub);
        };
    }
}
