package com.ferrecotiza.customer;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface CustomerRepository extends JpaRepository<Customer, Long> {

    List<Customer> findTop20ByNameContainingIgnoreCaseOrPhoneContainingOrderByNameAsc(String name, String phone);

    List<Customer> findTop20ByOrderByNameAsc();

    Optional<Customer> findFirstByPhoneAndNameIgnoreCase(String phone, String name);
}
