package app.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public record RoleChangeRequest(@NotBlank @Pattern(regexp = "ADMIN|MANAGER|STAFF", message = "must be ADMIN, MANAGER or STAFF") String role) {}
