package app.service;

import app.dto.SupplierRequest;
import app.dto.SupplierResponse;
import app.exception.ConflictException;
import app.exception.NotFoundException;
import app.model.Supplier;
import app.repository.ProductRepository;
import app.repository.SupplierRepository;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class SupplierService {
    private final SupplierRepository suppliers;
    private final ProductRepository products;

    public SupplierService(SupplierRepository suppliers, ProductRepository products) {
        this.suppliers = suppliers;
        this.products = products;
    }

    @Transactional(readOnly = true)
    public List<SupplierResponse> list() {
        return suppliers.findByActiveTrueOrderByNameAsc().stream().map(SupplierResponse::of).toList();
    }

    @Transactional(readOnly = true)
    public SupplierResponse get(Long id) {
        return SupplierResponse.of(find(id));
    }

    @Transactional
    public SupplierResponse create(SupplierRequest r) {
        if (suppliers.existsByNameIgnoreCase(r.name())) {
            throw new ConflictException("A supplier named '" + r.name() + "' already exists");
        }
        return SupplierResponse.of(suppliers.save(new Supplier(r.name(), r.email(), r.phone())));
    }

    @Transactional
    public SupplierResponse update(Long id, SupplierRequest r) {
        Supplier s = find(id);
        s.update(r.name(), r.email(), r.phone());
        return SupplierResponse.of(s);
    }

    @Transactional
    public void deactivate(Long id) {
        Supplier s = find(id);
        if (products.findByActiveTrue().stream().anyMatch(p -> p.getSupplier().getId().equals(id))) {
            throw new ConflictException("This supplier still has active products. Move or remove them first.");
        }
        s.deactivate();
    }

    Supplier find(Long id) {
        return suppliers.findById(id).orElseThrow(() -> new NotFoundException("Supplier", id));
    }
}
