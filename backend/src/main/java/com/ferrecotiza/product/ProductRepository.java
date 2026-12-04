package com.ferrecotiza.product;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface ProductRepository extends JpaRepository<Product, Long>, JpaSpecificationExecutor<Product> {

    /** Bloquea la fila (SELECT ... FOR UPDATE) para serializar movimientos de stock del mismo producto. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from Product p where p.id = :id and p.active = true")
    Optional<Product> findActiveForUpdate(@Param("id") Long id);

    /** Bloquea varios productos a la vez, siempre en orden de id para evitar interbloqueos. */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from Product p where p.id in :ids order by p.id")
    List<Product> findAllByIdInForUpdate(@Param("ids") Collection<Long> ids);

    /** Mayor número usado en códigos con formato PREFIJO-123 (0 si no hay ninguno). */
    @Query(value = """
            select coalesce(max(cast(substring(code from char_length(:prefix) + 2) as integer)), 0)
            from products where code ~ ('^' || :prefix || '-[0-9]{1,9}$')
            """, nativeQuery = true)
    int maxCodeNumber(@Param("prefix") String prefix);

    boolean existsByCodeIgnoreCase(String code);

    boolean existsByCodeIgnoreCaseAndIdNot(String code, Long id);
}
