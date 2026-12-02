package app.controller;

import app.dto.DashboardSummary;
import app.model.RequestStatus;
import app.repository.*;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@Tag(name = "Dashboard")
public class DashboardController {
    private final ProductRepository products;
    private final SupplierRepository suppliers;
    private final PurchaseRequestRepository requests;

    public DashboardController(ProductRepository products, SupplierRepository suppliers, PurchaseRequestRepository requests) {
        this.products = products;
        this.suppliers = suppliers;
        this.requests = requests;
    }

    @Operation(summary = "Counts for the dashboard")
    @GetMapping("/api/dashboard")
    public DashboardSummary summary() {
        var active = products.findByActiveTrue();
        long low = active.stream().filter(p -> p.getStock() <= p.getReorderLevel()).count();
        return new DashboardSummary(active.size(), low, suppliers.findByActiveTrueOrderByNameAsc().size(),
                requests.countByStatus(RequestStatus.PENDING), requests.countByStatus(RequestStatus.APPROVED),
                requests.countByStatus(RequestStatus.RECEIVED));
    }
}
