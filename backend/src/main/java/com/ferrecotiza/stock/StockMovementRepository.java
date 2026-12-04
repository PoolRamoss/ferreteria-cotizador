package com.ferrecotiza.stock;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;

public interface StockMovementRepository extends JpaRepository<StockMovement, Long>,
        JpaSpecificationExecutor<StockMovement> {

    @Override
    @EntityGraph(attributePaths = {"product", "createdBy"})
    Page<StockMovement> findAll(Specification<StockMovement> spec, Pageable pageable);

    /** Stock actual = entradas - salidas, leído siempre de la base (sin caché de la sesión). */
    @Query("""
            select coalesce(sum(case when m.type = com.ferrecotiza.stock.MovementType.IN
                                     then m.quantity else -m.quantity end), 0)
            from StockMovement m where m.product.id = :productId
            """)
    BigDecimal currentStock(@Param("productId") Long productId);
}
