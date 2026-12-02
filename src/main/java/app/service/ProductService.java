package app.service;

import app.dto.*;
import app.exception.ConflictException;
import app.exception.InsufficientStockException;
import app.exception.NotFoundException;
import app.model.MovementType;
import app.model.Product;
import app.model.StockMovement;
import app.model.RequestStatus;
import app.repository.ProductRepository;
import app.repository.PurchaseRequestRepository;
import app.repository.StockMovementRepository;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ProductService {
    private static final Logger log = LoggerFactory.getLogger(ProductService.class);

    private final ProductRepository products;
    private final StockMovementRepository movements;
    private final SupplierService suppliers;
    private final PurchaseRequestRepository requests;

    public ProductService(ProductRepository products, StockMovementRepository movements, SupplierService suppliers,
                          PurchaseRequestRepository requests) {
        this.requests = requests;
        this.products = products;
        this.movements = movements;
        this.suppliers = suppliers;
    }

    @Transactional(readOnly = true)
    public PageResponse<ProductResponse> list(String category, String search, Integer stockBelow, Pageable pageable) {
        Page<Product> page;
        if (stockBelow != null) {
            page = products.findByActiveTrueAndStockLessThan(stockBelow, pageable);
        } else if (category != null && !category.isBlank()) {
            page = products.findByActiveTrueAndCategoryIgnoreCase(category, pageable);
        } else if (search != null && !search.isBlank()) {
            page = products.findByActiveTrueAndNameContainingIgnoreCase(search, pageable);
        } else {
            page = products.findByActiveTrue(pageable);
        }
        return PageResponse.of(page.map(ProductResponse::of));
    }

    @Transactional(readOnly = true)
    public ProductResponse get(Long id) {
        return ProductResponse.of(find(id));
    }

    @Transactional(readOnly = true)
    public List<LowStockItem> lowStock() {
        return products.findByActiveTrue().stream()
                .filter(p -> p.getStock() <= p.getReorderLevel())
                .map(LowStockItem::of)
                .sorted((a, b) -> Integer.compare(b.shortBy(), a.shortBy()))
                .toList();
    }

    @Transactional
    public ProductResponse create(ProductRequest r, String username) {
        if (products.existsBySkuIgnoreCase(r.sku())) {
            throw new ConflictException("A product with SKU '" + r.sku() + "' already exists");
        }
        Product p = products.save(new Product(r.sku().toUpperCase(), r.name(), r.category().toUpperCase(),
                r.price(), r.stock(), r.reorderLevel(), suppliers.find(r.supplierId())));
        if (r.stock() > 0) {
            movements.save(new StockMovement(p, MovementType.ADJUSTMENT, r.stock(), r.stock(), "Opening stock", null, username));
        }
        log.info("Product {} created by {}", p.getSku(), username);
        return ProductResponse.of(p);
    }

    @Transactional
    public ProductResponse update(Long id, ProductUpdateRequest r) {
        Product p = find(id);
        p.update(r.name(), r.category().toUpperCase(), r.price(), r.reorderLevel(), suppliers.find(r.supplierId()));
        return ProductResponse.of(p);
    }

    @Transactional
    public void deactivate(Long id) {
        Product p = find(id);
        if (requests.existsByProductIdAndStatusIn(id, List.of(RequestStatus.PENDING, RequestStatus.APPROVED))) {
            throw new ConflictException("This product has open purchase requests. Finish or cancel them first.");
        }
        p.deactivate();
    }

    /** Stock change and its movement record are saved together, or not at all. */
    @Transactional
    public ProductResponse adjustStock(Long id, StockAdjustmentRequest r, String username) {
        Product p = products.findByIdForUpdate(id).orElseThrow(() -> new NotFoundException("Product", id));   // row lock
        int newStock = p.getStock() + r.change();
        if (newStock < 0) {
            throw new app.exception.InsufficientStockException(
                    "Stock cannot go below zero. Current stock is " + p.getStock() + ".");
        }
        p.addStock(r.change());
        movements.save(new StockMovement(p, MovementType.ADJUSTMENT, r.change(), newStock, r.note(), null, username));
        log.info("Stock of {} adjusted by {} ({})", p.getSku(), r.change(), username);
        return ProductResponse.of(p);
    }

    /**
     * Takes stock out (for example items handed to a team). The stock change and its movement record are
     * saved together. If the stock is too low, an unchecked exception rolls back everything.
     */
    @Transactional
    public ProductResponse issueStock(Long id, IssueStockRequest r, String username) {
        Product p = products.findByIdForUpdate(id).orElseThrow(() -> new NotFoundException("Product", id));
        if (r.quantity() > p.getStock()) {
            throw new InsufficientStockException("Only " + p.getStock() + " in stock. You asked for " + r.quantity() + ".");
        }
        p.addStock(-r.quantity());
        movements.save(new StockMovement(p, MovementType.ISSUE, -r.quantity(), p.getStock(), r.note(), null, username));
        log.info("{} units of {} issued by {}", r.quantity(), p.getSku(), username);
        return ProductResponse.of(p);
    }

    @Transactional(readOnly = true)
    public PageResponse<StockMovementResponse> movements(Long productId, Pageable pageable) {
        if (productId != null) {
            find(productId);
            return PageResponse.of(movements.findByProductIdOrderByCreatedAtDesc(productId, pageable).map(StockMovementResponse::of));
        }
        return PageResponse.of(movements.findAllByOrderByCreatedAtDesc(pageable).map(StockMovementResponse::of));
    }

    Product find(Long id) {
        return products.findById(id).orElseThrow(() -> new NotFoundException("Product", id));
    }
}
