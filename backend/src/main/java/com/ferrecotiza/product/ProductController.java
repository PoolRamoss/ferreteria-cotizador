package com.ferrecotiza.product;

import com.ferrecotiza.product.ProductDtos.CategoryResponse;
import com.ferrecotiza.product.ProductDtos.ProductRequest;
import com.ferrecotiza.product.ProductDtos.ProductResponse;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/api")
@Tag(name = "Productos")
public class ProductController {

    private final ProductService service;
    private final CategoryRepository categories;

    public ProductController(ProductService service, CategoryRepository categories) {
        this.service = service;
        this.categories = categories;
    }

    @GetMapping("/products")
    @Operation(summary = "Lista productos con búsqueda por nombre o código, filtro por categoría y stock bajo")
    public Page<ProductResponse> list(@RequestParam(required = false) String q,
                                      @RequestParam(required = false) Long categoryId,
                                      @RequestParam(defaultValue = "false") boolean lowStock,
                                      @PageableDefault(size = 20, sort = "name") Pageable pageable) {
        return service.search(q, categoryId, lowStock, pageable);
    }

    @GetMapping("/products/{id}")
    @Operation(summary = "Detalle de un producto")
    public ProductResponse get(@PathVariable Long id) {
        return service.get(id);
    }

    @PostMapping("/products")
    @Operation(summary = "Crea un producto")
    public ResponseEntity<ProductResponse> create(@Valid @RequestBody ProductRequest request,
                                                  Authentication authentication) {
        ProductResponse created = service.create(request, authentication.getName());
        return ResponseEntity.created(URI.create("/api/products/" + created.id())).body(created);
    }

    @PutMapping("/products/{id}")
    @Operation(summary = "Actualiza un producto")
    public ProductResponse update(@PathVariable Long id, @Valid @RequestBody ProductRequest request) {
        return service.update(id, request);
    }

    @DeleteMapping("/products/{id}")
    @Operation(summary = "Da de baja un producto (baja lógica)")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        service.deactivate(id);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/categories")
    @Operation(summary = "Lista las categorías")
    public List<CategoryResponse> categories() {
        return categories.findAllByOrderByNameAsc().stream()
                .map(c -> new CategoryResponse(c.getId(), c.getName()))
                .toList();
    }
}
