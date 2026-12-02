package app.dto;

import jakarta.validation.constraints.*;

public record PurchaseRequestCreate(
        @NotNull Long productId,
        @Min(value = 1, message = "must be at least 1") @Max(value = 10000, message = "must be at most 10000") int quantity,
        @NotBlank @Size(max = 300) String reason) {}
