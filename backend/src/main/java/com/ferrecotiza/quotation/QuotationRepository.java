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

import java.util.Optional;

public interface QuotationRepository extends JpaRepository<Quotation, Long>, JpaSpecificationExecutor<Quotation> {

    @Override
    @EntityGraph(attributePaths = "customer")
    Page<Quotation> findAll(Specification<Quotation> spec, Pageable pageable);

    /** Bloquea la cotización para que dos aceptaciones simultáneas no descuenten el stock dos veces. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select q from Quotation q where q.id = :id")
    Optional<Quotation> findByIdForUpdate(@Param("id") Long id);

    @Query(value = "select nextval('quotation_number_seq')", nativeQuery = true)
    Long nextNumber();
}
