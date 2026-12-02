package app.dto;

import app.model.Product;

public record LowStockItem(Long productId, String sku, String name, String category, int stock,
                           int reorderLevel, int shortBy, String supplierName) {
    public static LowStockItem of(Product p) {
        return new LowStockItem(p.getId(), p.getSku(), p.getName(), p.getCategory(), p.getStock(),
                p.getReorderLevel(), p.getReorderLevel() - p.getStock(), p.getSupplier().getName());
    }
}
