package com.ferrecotiza.product;

import com.ferrecotiza.common.ConflictException;
import com.ferrecotiza.common.NotFoundException;
import com.ferrecotiza.product.ProductDtos.ProductRequest;
import com.ferrecotiza.product.ProductDtos.ProductResponse;
import com.ferrecotiza.stock.StockService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class ProductService {

    private final ProductRepository products;
    private final CategoryRepository categories;
    private final ProductStockRepository stocks;
    private final StockService stockService;

    public ProductService(ProductRepository products, CategoryRepository categories,
                          ProductStockRepository stocks, StockService stockService) {
        this.products = products;
        this.categories = categories;
        this.stocks = stocks;
        this.stockService = stockService;
    }

    @Transactional(readOnly = true)
    public Page<ProductResponse> search(String text, Long categoryId, boolean lowStock, Pageable pageable) {
        Specification<Product> spec = Specification.where(ProductSpecifications.active())
                .and(ProductSpecifications.matches(text))
                .and(ProductSpecifications.inCategory(categoryId));
        if (lowStock) {
            spec = spec.and(ProductSpecifications.lowStock());
        }
        Page<Product> page = products.findAll(spec, pageable);
        Map<Long, BigDecimal> stockById = stocks
                .findAllByProductIdIn(page.getContent().stream().map(Product::getId).toList())
                .stream()
                .collect(Collectors.toMap(ProductStock::getProductId, ProductStock::getCurrentStock));
        return page.map(p -> toResponse(p, stockById.getOrDefault(p.getId(), BigDecimal.ZERO)));
    }

    @Transactional(readOnly = true)
    public ProductResponse get(Long id) {
        return toResponse(find(id));
    }

    @Transactional
    public ProductResponse create(ProductRequest request, String userEmail) {
        boolean generate = request.code() == null || request.code().isBlank();
        Category category = generate ? findCategoryForUpdate(request.categoryId()) : findCategory(request.categoryId());
        String code = generate ? generateCode(category) : normalizeCode(request.code());
        if (products.existsByCodeIgnoreCase(code)) {
            throw duplicateCode(code);
        }
        Product product = new Product(code, request.name().trim(), category,
                request.unit(), request.cost(), request.salePrice(), request.minStock());
        products.saveAndFlush(product);
        stockService.registerInitial(product, request.initialStock(), userEmail);
        return toResponse(product);
    }

    @Transactional
    public ProductResponse update(Long id, ProductRequest request) {
        Product product = find(id);
        String code = request.code() == null || request.code().isBlank()
                ? product.getCode()
                : normalizeCode(request.code());
        if (products.existsByCodeIgnoreCaseAndIdNot(code, id)) {
            throw duplicateCode(code);
        }
        product.update(code, request.name().trim(), findCategory(request.categoryId()),
                request.unit(), request.cost(), request.salePrice(), request.minStock());
        products.saveAndFlush(product);
        return toResponse(product);
    }

    /** Baja lógica: el producto sigue existiendo para el historial de movimientos y cotizaciones. */
    @Transactional
    public void deactivate(Long id) {
        find(id).deactivate();
    }

    private Product find(Long id) {
        return products.findById(id)
                .filter(Product::isActive)
                .orElseThrow(() -> new NotFoundException("El producto no existe"));
    }

    private Category findCategory(Long id) {
        return categories.findById(id)
                .orElseThrow(() -> new ConflictException("La categoría seleccionada no existe", "categoryId"));
    }

    private Category findCategoryForUpdate(Long id) {
        return categories.findByIdForUpdate(id)
                .orElseThrow(() -> new ConflictException("La categoría seleccionada no existe", "categoryId"));
    }

    /** Siguiente código libre de la categoría: PREFIJO-001, PREFIJO-002... */
    private String generateCode(Category category) {
        int next = products.maxCodeNumber(category.getCodePrefix()) + 1;
        return "%s-%03d".formatted(category.getCodePrefix(), next);
    }

    private static String normalizeCode(String code) {
        return code.trim().toUpperCase();
    }

    private static ConflictException duplicateCode(String code) {
        return new ConflictException("Ya existe un producto con el código " + code, "code");
    }

    private ProductResponse toResponse(Product product) {
        BigDecimal stock = stocks.findById(product.getId()).map(ProductStock::getCurrentStock).orElse(BigDecimal.ZERO);
        return toResponse(product, stock);
    }

    private ProductResponse toResponse(Product p, BigDecimal stock) {
        return new ProductResponse(p.getId(), p.getCode(), p.getName(), p.getCategory().getId(),
                p.getCategory().getName(), p.getUnit(), p.getCost(), p.getSalePrice(), p.getMinStock(),
                stock, stock.compareTo(p.getMinStock()) <= 0, p.isActive());
    }
}
