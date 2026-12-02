package app.unit;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import app.exception.ConflictException;
import app.exception.ForbiddenActionException;
import app.model.*;
import app.repository.*;
import app.service.PurchaseRequestService;
import java.math.BigDecimal;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

/** The approval rules, tested without Spring or a database. */
@ExtendWith(MockitoExtension.class)
class PurchaseRequestServiceTest {

    @Mock PurchaseRequestRepository requests;
    @Mock ProductRepository products;
    @Mock StockMovementRepository movements;
    @Mock UserRepository users;

    PurchaseRequestService service;
    PurchaseRequest request;
    User staff, manager;
    Product product;

    @BeforeEach
    void setUp() {
        service = new PurchaseRequestService(requests, products, movements, users);
        staff = User.create("staff", "hash", "Sneha");
        manager = User.create("manager", "hash", "Manoj");
        product = new Product("STN-002", "Blue Pen", "STATIONERY", new BigDecimal("250.00"), 18, 20,
                new Supplier("Sharma", null, null));
        request = new PurchaseRequest(product, 30, "Need pens", staff);
    }

    @Test
    void approve_marksRequestApproved() {
        when(requests.findByIdForUpdate(1L)).thenReturn(Optional.of(request));
        when(users.findByUsername("manager")).thenReturn(Optional.of(manager));

        var result = service.approve(1L, "ok", "manager");

        assertEquals("APPROVED", result.status());
        assertEquals("manager", result.decidedBy());
    }

    @Test
    void approve_throws_whenApproverIsTheRequester() {
        when(requests.findByIdForUpdate(1L)).thenReturn(Optional.of(request));

        assertThrows(ForbiddenActionException.class, () -> service.approve(1L, null, "staff"));
        assertEquals(RequestStatus.PENDING, request.getStatus());
    }

    @Test
    void approve_throws_whenAlreadyDecided() {
        request.reject(manager, "no");
        when(requests.findByIdForUpdate(1L)).thenReturn(Optional.of(request));

        assertThrows(ConflictException.class, () -> service.approve(1L, null, "manager"));
    }

    @Test
    void receive_throws_whenNotApproved() {
        when(requests.findByIdForUpdate(1L)).thenReturn(Optional.of(request));

        assertThrows(ConflictException.class, () -> service.receive(1L, "manager"));
        assertEquals(18, product.getStock());
        verifyNoInteractions(movements);
    }

    @Test
    void receive_addsStockAndSavesOneMovement() {
        request.approve(manager, "ok");
        when(requests.findByIdForUpdate(1L)).thenReturn(Optional.of(request));
        when(products.findByIdForUpdate(any())).thenReturn(Optional.of(product));

        var result = service.receive(1L, "manager");

        assertEquals("RECEIVED", result.status());
        assertEquals(48, product.getStock());
        verify(movements, times(1)).save(any(StockMovement.class));
    }
}
