package app.dto;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;

public record ProductRequest(
        @NotBlank @Size(max = 30) @Pattern(regexp = "[A-Za-z0-9-]+", message = "use letters, numbers and dashes only") String sku,
        @NotBlank @Size(max = 120) String name,
        @NotBlank @Size(max = 40) String category,
        @NotNull @Positive @Digits(integer = 8, fraction = 2) BigDecimal price,
        @Min(0) int stock,
        @Min(0) int reorderLevel,
        @NotNull Long supplierId) {}
