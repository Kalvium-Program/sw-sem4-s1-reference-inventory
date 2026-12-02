package app.controller;

import app.dto.*;
import app.service.ProductService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.List;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
@Tag(name = "Products and stock")
public class ProductController {
    private static final java.util.Set<String> SORTABLE = java.util.Set.of("name", "price", "stock", "category", "sku");
    private final ProductService service;

    public ProductController(ProductService service) { this.service = service; }

    @Operation(summary = "List products with paging, sorting, a category filter or a name search")
    @GetMapping("/products")
    public PageResponse<ProductResponse> list(
            @RequestParam(required = false) String category,
            @RequestParam(required = false) String search,
            @RequestParam(required = false) Integer stockBelow,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            @RequestParam(defaultValue = "name") String sortBy,
            @RequestParam(defaultValue = "asc") String direction) {
        String field = SORTABLE.contains(sortBy) ? sortBy : "name";
        Sort sort = "desc".equalsIgnoreCase(direction) ? Sort.by(field).descending() : Sort.by(field).ascending();
        return service.list(category, search, stockBelow, PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 50), sort));
    }

    @Operation(summary = "Get one product")
    @GetMapping("/products/{id}")
    public ProductResponse get(@PathVariable Long id) { return service.get(id); }

    @Operation(summary = "Create a product (ADMIN, MANAGER)")
    @PostMapping("/products")
    public ResponseEntity<ProductResponse> create(@Valid @RequestBody ProductRequest r, Authentication auth) {
        ProductResponse p = service.create(r, auth.getName());
        return ResponseEntity.created(URI.create("/api/products/" + p.id())).body(p);
    }

    @Operation(summary = "Update a product (ADMIN, MANAGER)")
    @PutMapping("/products/{id}")
    public ProductResponse update(@PathVariable Long id, @Valid @RequestBody ProductUpdateRequest r) {
        return service.update(id, r);
    }

    @Operation(summary = "Deactivate a product (ADMIN, MANAGER)")
    @DeleteMapping("/products/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        service.deactivate(id);
        return ResponseEntity.noContent().build();
    }

    @Operation(summary = "Adjust stock up or down and record the movement (ADMIN, MANAGER)")
    @PostMapping("/products/{id}/adjust-stock")
    public ProductResponse adjust(@PathVariable Long id, @Valid @RequestBody StockAdjustmentRequest r, Authentication auth) {
        return service.adjustStock(id, r, auth.getName());
    }

    @Operation(summary = "Take stock out, for example items handed to a team. Stock cannot go below zero (ADMIN, MANAGER)")
    @PostMapping("/products/{id}/issue-stock")
    public ProductResponse issue(@PathVariable Long id, @Valid @RequestBody IssueStockRequest r, Authentication auth) {
        return service.issueStock(id, r, auth.getName());
    }

    @Operation(summary = "Products at or below their reorder level, biggest shortage first")
    @GetMapping("/reports/low-stock")
    public List<LowStockItem> lowStock() { return service.lowStock(); }

    @Operation(summary = "Stock movement history, newest first. Optional productId filter")
    @GetMapping("/stock-movements")
    public PageResponse<StockMovementResponse> movements(
            @RequestParam(required = false) Long productId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        return service.movements(productId, PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 50)));
    }
}
