package app.controller;

import app.dto.*;
import app.model.RequestStatus;
import app.security.CurrentUser;
import app.service.PurchaseRequestService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.net.URI;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/purchase-requests")
@Tag(name = "Purchase requests")
public class PurchaseRequestController {
    private final PurchaseRequestService service;

    public PurchaseRequestController(PurchaseRequestService service) { this.service = service; }

    @Operation(summary = "List requests. STAFF see only their own; MANAGER and ADMIN see all")
    @GetMapping
    public PageResponse<PurchaseRequestResponse> list(
            @RequestParam(required = false) RequestStatus status,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size,
            Authentication auth) {
        boolean all = CurrentUser.hasAnyRole(auth, "MANAGER", "ADMIN");
        return service.list(status, !all, auth.getName(),
                PageRequest.of(Math.max(page, 0), Math.min(Math.max(size, 1), 50), Sort.by("createdAt").descending()));
    }

    @Operation(summary = "Get one request")
    @GetMapping("/{id}")
    public PurchaseRequestResponse get(@PathVariable Long id, Authentication auth) {
        return service.get(id, auth.getName(), CurrentUser.hasAnyRole(auth, "MANAGER", "ADMIN"));
    }

    @Operation(summary = "Raise a purchase request")
    @PostMapping
    public ResponseEntity<PurchaseRequestResponse> create(@Valid @RequestBody PurchaseRequestCreate c, Authentication auth) {
        PurchaseRequestResponse r = service.create(c, auth.getName());
        return ResponseEntity.created(URI.create("/api/purchase-requests/" + r.id())).body(r);
    }

    @Operation(summary = "Approve a PENDING request (MANAGER, ADMIN). You cannot approve your own request")
    @PostMapping("/{id}/approve")
    public PurchaseRequestResponse approve(@PathVariable Long id, @Valid @RequestBody(required = false) DecisionRequest d, Authentication auth) {
        return service.approve(id, d == null ? null : d.note(), auth.getName());
    }

    @Operation(summary = "Reject a PENDING request (MANAGER, ADMIN). You cannot reject your own request")
    @PostMapping("/{id}/reject")
    public PurchaseRequestResponse reject(@PathVariable Long id, @Valid @RequestBody(required = false) DecisionRequest d, Authentication auth) {
        return service.reject(id, d == null ? null : d.note(), auth.getName());
    }

    @Operation(summary = "Cancel your own PENDING request")
    @PostMapping("/{id}/cancel")
    public PurchaseRequestResponse cancel(@PathVariable Long id, Authentication auth) {
        return service.cancel(id, auth.getName());
    }

    @Operation(summary = "Receive the goods of an APPROVED request: stock goes up and a movement is recorded (MANAGER, ADMIN)")
    @PostMapping("/{id}/receive")
    public PurchaseRequestResponse receive(@PathVariable Long id, Authentication auth) {
        return service.receive(id, auth.getName());
    }
}
