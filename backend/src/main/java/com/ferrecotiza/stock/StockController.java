package com.ferrecotiza.stock;

import com.ferrecotiza.product.ProductDtos.ProductResponse;
import com.ferrecotiza.product.ProductService;
import com.ferrecotiza.stock.StockDtos.MovementRequest;
import com.ferrecotiza.stock.StockDtos.MovementResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;
import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/stock")
@Tag(name = "Stock")
public class StockController {

    private final StockService stock;
    private final ProductService products;

    public StockController(StockService stock, ProductService products) {
        this.stock = stock;
        this.products = products;
    }

    @PostMapping("/movements")
    @Operation(summary = "Registra una entrada o salida de stock")
    public ResponseEntity<MovementResponse> register(@Valid @RequestBody MovementRequest request,
                                                     Authentication authentication) {
        MovementResponse created = stock.register(request, authentication.getName());
        return ResponseEntity.created(URI.create("/api/stock/movements/" + created.id())).body(created);
    }

    @GetMapping("/movements")
    @Operation(summary = "Historial de movimientos, filtrable por producto, tipo y rango de fechas")
    public Page<MovementResponse> list(@RequestParam(required = false) Long productId,
                                       @RequestParam(required = false) MovementType type,
                                       @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
                                       @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
                                       @PageableDefault(size = 20, sort = {"occurredAt", "id"},
                                               direction = Sort.Direction.DESC) Pageable pageable) {
        return stock.list(productId, type, from, to, pageable);
    }

    @GetMapping("/low")
    @Operation(summary = "Productos con stock bajo (stock actual menor o igual al mínimo)")
    public List<ProductResponse> low() {
        return products.search(null, null, true, PageRequest.of(0, 100, Sort.by("name"))).getContent();
    }
}
