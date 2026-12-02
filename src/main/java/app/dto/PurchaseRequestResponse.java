package app.dto;

import app.model.PurchaseRequest;
import java.time.Instant;

public record PurchaseRequestResponse(Long id, Long productId, String productName, String sku, int quantity,
                                      String status, String reason, String requestedBy, String decidedBy,
                                      String decisionNote, Instant createdAt, Instant decidedAt, Instant receivedAt) {
    public static PurchaseRequestResponse of(PurchaseRequest r) {
        return new PurchaseRequestResponse(r.getId(), r.getProduct().getId(), r.getProduct().getName(),
                r.getProduct().getSku(), r.getQuantity(), r.getStatus().name(), r.getReason(),
                r.getRequestedBy().getUsername(),
                r.getDecidedBy() == null ? null : r.getDecidedBy().getUsername(),
                r.getDecisionNote(), r.getCreatedAt(), r.getDecidedAt(), r.getReceivedAt());
    }
}
