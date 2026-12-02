package app.unit;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import app.dto.IssueStockRequest;
import app.exception.InsufficientStockException;
import app.exception.NotFoundException;
import app.model.Product;
import app.model.StockMovement;
import app.model.Supplier;
import app.repository.ProductRepository;
import app.repository.PurchaseRequestRepository;
import app.repository.StockMovementRepository;
import app.service.ProductService;
import app.service.SupplierService;
import java.math.BigDecimal;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

/** Unit tests: no Spring, no database. The repositories are Mockito mocks. */
@ExtendWith(MockitoExtension.class)
class ProductServiceTest {

    @Mock ProductRepository products;
    @Mock StockMovementRepository movements;
    @Mock SupplierService suppliers;
    @Mock PurchaseRequestRepository requests;

    ProductService service;
    Product pen;

    @BeforeEach
    void setUp() {
        service = new ProductService(products, movements, suppliers, requests);
        pen = new Product("STN-002", "Blue Pen", "STATIONERY", new BigDecimal("250.00"), 18, 20,
                new Supplier("Sharma", null, null));
    }

    @Test
    void issueStock_reducesStockAndSavesAMovement() {
        when(products.findByIdForUpdate(1L)).thenReturn(Optional.of(pen));

        var result = service.issueStock(1L, new IssueStockRequest(5, "For the lab"), "manager");

        assertEquals(13, result.stock());
        ArgumentCaptor<StockMovement> saved = ArgumentCaptor.forClass(StockMovement.class);
        verify(movements).save(saved.capture());
        assertEquals(-5, saved.getValue().getQuantityChange());
        assertEquals(13, saved.getValue().getBalanceAfter());
    }

    @Test
    void issueStock_throws_whenStockTooLow() {
        when(products.findByIdForUpdate(1L)).thenReturn(Optional.of(pen));

        var ex = assertThrows(InsufficientStockException.class,
                () -> service.issueStock(1L, new IssueStockRequest(19, "Too many"), "manager"));

        assertTrue(ex.getMessage().contains("18"));
        assertEquals(18, pen.getStock(), "stock must not change when the rule fails");
        verify(movements, never()).save(any());
    }

    @Test
    void issueStock_throws_whenProductMissing() {
        when(products.findByIdForUpdate(99L)).thenReturn(Optional.empty());

        assertThrows(NotFoundException.class, () -> service.issueStock(99L, new IssueStockRequest(1, "x"), "manager"));
        verifyNoInteractions(movements);
    }

    @Test
    void get_throws_whenProductMissing() {
        when(products.findById(5L)).thenReturn(Optional.empty());
        assertThrows(NotFoundException.class, () -> service.get(5L));
    }
}
