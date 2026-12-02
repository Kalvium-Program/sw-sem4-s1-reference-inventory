package app.dto;

import app.model.StockMovement;
import java.time.Instant;

public record StockMovementResponse(Long id, Long productId, String productName, String type,
                                    int quantityChange, int balanceAfter, String note,
                                    Long requestId, String createdBy, Instant createdAt) {
    public static StockMovementResponse of(StockMovement m) {
        return new StockMovementResponse(m.getId(), m.getProduct().getId(), m.getProduct().getName(),
                m.getType().name(), m.getQuantityChange(), m.getBalanceAfter(), m.getNote(),
                m.getReferenceRequestId(), m.getCreatedBy(), m.getCreatedAt());
    }
}
