package app.dto;

import app.model.Product;
import java.math.BigDecimal;

public record ProductResponse(Long id, String sku, String name, String category, BigDecimal price,
                              int stock, int reorderLevel, boolean lowStock,
                              Long supplierId, String supplierName) {
    public static ProductResponse of(Product p) {
        return new ProductResponse(p.getId(), p.getSku(), p.getName(), p.getCategory(), p.getPrice(),
                p.getStock(), p.getReorderLevel(), p.getStock() <= p.getReorderLevel(),
                p.getSupplier().getId(), p.getSupplier().getName());
    }
}
