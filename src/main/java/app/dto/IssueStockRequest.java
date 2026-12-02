package app.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record IssueStockRequest(@Min(1) @Max(10000) int quantity, @NotBlank @Size(max = 200) String note) {}
