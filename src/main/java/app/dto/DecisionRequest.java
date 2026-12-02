package app.dto;

import jakarta.validation.constraints.Size;

public record DecisionRequest(@Size(max = 300) String note) {}
