package com.ferrecotiza.product;

import org.springframework.data.repository.Repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

public interface ProductStockRepository extends Repository<ProductStock, Long> {

    Optional<ProductStock> findById(Long productId);

    List<ProductStock> findAllByProductIdIn(Collection<Long> productIds);
}
