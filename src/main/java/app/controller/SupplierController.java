package app.controller;

import app.dto.SupplierRequest;
import app.dto.SupplierResponse;
import app.service.SupplierService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.List;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/suppliers")
@Tag(name = "Suppliers")
public class SupplierController {
    private final SupplierService service;

    public SupplierController(SupplierService service) { this.service = service; }

    @Operation(summary = "List active suppliers")
    @GetMapping
    public List<SupplierResponse> list() { return service.list(); }

    @Operation(summary = "Get one supplier")
    @GetMapping("/{id}")
    public SupplierResponse get(@PathVariable Long id) { return service.get(id); }

    @Operation(summary = "Create a supplier (ADMIN, MANAGER)")
    @PostMapping
    public ResponseEntity<SupplierResponse> create(@Valid @RequestBody SupplierRequest r) {
        SupplierResponse s = service.create(r);
        return ResponseEntity.created(URI.create("/api/suppliers/" + s.id())).body(s);
    }

    @Operation(summary = "Update a supplier (ADMIN, MANAGER)")
    @PutMapping("/{id}")
    public SupplierResponse update(@PathVariable Long id, @Valid @RequestBody SupplierRequest r) {
        return service.update(id, r);
    }

    @Operation(summary = "Deactivate a supplier with no active products (ADMIN, MANAGER)")
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Long id) {
        service.deactivate(id);
        return ResponseEntity.noContent().build();
    }
}
