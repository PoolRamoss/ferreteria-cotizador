package com.ferrecotiza.quotation;

import jakarta.persistence.LockModeType;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface QuotationRepository extends JpaRepository<Quotation, Long>, JpaSpecificationExecutor<Quotation> {

    @Override
    @EntityGraph(attributePaths = "customer")
    Page<Quotation> findAll(Specification<Quotation> spec, Pageable pageable);

    /** Bloquea la cotización para que dos aceptaciones simultáneas no descuenten el stock dos veces. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select q from Quotation q where q.id = :id")
    Optional<Quotation> findByIdForUpdate(@Param("id") Long id);

    @EntityGraph(attributePaths = "customer")
    List<Quotation> findTop5ByStatusInOrderByCreatedAtDescIdDesc(Collection<QuotationStatus> statuses);

    long countByStatusIn(Collection<QuotationStatus> statuses);

    @Query("select coalesce(sum(q.total), 0) from Quotation q where q.status in :statuses")
    BigDecimal sumTotalByStatusIn(@Param("statuses") Collection<QuotationStatus> statuses);

    long countByStatusAndAcceptedAtGreaterThanEqualAndAcceptedAtLessThan(QuotationStatus status, Instant from, Instant to);

    @Query("""
            select coalesce(sum(q.total), 0) from Quotation q
            where q.status = com.ferrecotiza.quotation.QuotationStatus.ACCEPTED
              and q.acceptedAt >= :from and q.acceptedAt < :to
            """)
    BigDecimal sumAcceptedBetween(@Param("from") Instant from, @Param("to") Instant to);

    @Query(value = "select nextval('quotation_number_seq')", nativeQuery = true)
    Long nextNumber();
}
