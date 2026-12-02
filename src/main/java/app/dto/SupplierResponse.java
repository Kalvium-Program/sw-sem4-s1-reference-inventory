package app.dto;

import app.model.Supplier;

public record SupplierResponse(Long id, String name, String email, String phone, boolean active) {
    public static SupplierResponse of(Supplier s) {
        return new SupplierResponse(s.getId(), s.getName(), s.getEmail(), s.getPhone(), s.isActive());
    }
}
