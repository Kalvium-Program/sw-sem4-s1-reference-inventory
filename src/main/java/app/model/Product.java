package app.model;

import jakarta.persistence.*;
import java.math.BigDecimal;

@Entity
@Table(name = "products")
public class Product {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 30)
    private String sku;

    @Column(nullable = false, length = 120)
    private String name;

    @Column(nullable = false, length = 40)
    private String category;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal price;

    @Column(nullable = false)
    private int stock;

    @Column(name = "reorder_level", nullable = false)
    private int reorderLevel;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "supplier_id")
    private Supplier supplier;

    @Column(nullable = false)
    private boolean active = true;

    @Version
    private long version;

    protected Product() {}

    public Product(String sku, String name, String category, BigDecimal price,
                   int stock, int reorderLevel, Supplier supplier) {
        this.sku = sku;
        this.name = name;
        this.category = category;
        this.price = price;
        this.stock = stock;
        this.reorderLevel = reorderLevel;
        this.supplier = supplier;
    }

    public Long getId() { return id; }
    public String getSku() { return sku; }
    public String getName() { return name; }
    public String getCategory() { return category; }
    public BigDecimal getPrice() { return price; }
    public int getStock() { return stock; }
    public int getReorderLevel() { return reorderLevel; }
    public Supplier getSupplier() { return supplier; }
    public boolean isActive() { return active; }

    public void update(String name, String category, BigDecimal price, int reorderLevel, Supplier supplier) {
        this.name = name;
        this.category = category;
        this.price = price;
        this.reorderLevel = reorderLevel;
        this.supplier = supplier;
    }

    public void deactivate() { this.active = false; }

    public void addStock(int quantity) { this.stock += quantity; }
}
