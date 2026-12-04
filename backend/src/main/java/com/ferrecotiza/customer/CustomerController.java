package com.ferrecotiza.customer;

import com.ferrecotiza.customer.CustomerDtos.CustomerRequest;
import com.ferrecotiza.customer.CustomerDtos.CustomerResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/api/customers")
@Tag(name = "Clientes")
public class CustomerController {

    private final CustomerRepository customers;

    public CustomerController(CustomerRepository customers) {
        this.customers = customers;
    }

    @GetMapping
    @Operation(summary = "Busca clientes por nombre o teléfono (máximo 20 resultados)")
    @Transactional(readOnly = true)
    public List<CustomerResponse> search(@RequestParam(required = false) String q) {
        List<Customer> found = q == null || q.isBlank()
                ? customers.findTop20ByOrderByNameAsc()
                : customers.findTop20ByNameContainingIgnoreCaseOrPhoneContainingOrderByNameAsc(q.trim(), q.trim());
        return found.stream().map(CustomerResponse::from).toList();
    }

    @PostMapping
    @Operation(summary = "Crea un cliente (si ya existe uno con el mismo nombre y teléfono, lo devuelve)")
    @Transactional
    public ResponseEntity<CustomerResponse> create(@Valid @RequestBody CustomerRequest request) {
        String name = request.name().trim();
        String phone = request.phone().replaceAll("[ -]", "");
        Customer customer = customers.findFirstByPhoneAndNameIgnoreCase(phone, name)
                .orElseGet(() -> customers.save(new Customer(name, phone)));
        return ResponseEntity.created(URI.create("/api/customers/" + customer.getId()))
                .body(CustomerResponse.from(customer));
    }
}
