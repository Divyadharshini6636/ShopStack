package com.shopstack.product;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "products")
public class Product {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 160)
    private String name;
    @Column(nullable = false, length = 80)
    private String category;
    @Column(nullable = false, length = 120)
    private String brand;
    @Column(nullable = false, length = 2000)
    private String description;
    @Column(name = "image_url", nullable = false, length = 1000)
    private String imageUrl;
    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal price;
    @Column(name = "stock_quantity", nullable = false)
    private int stockQuantity;
    @Column(name = "vendor_name", nullable = false, length = 160)
    private String vendorName;
    @Column(name = "vendor_details", nullable = false, length = 500)
    private String vendorDetails;
    @Column(name = "vendor_profile_id")
    private Long vendorProfileId;
    @Column(name = "demo_product", nullable = false)
    private boolean demoProduct;
    @Column(name = "active", nullable = false)
    private boolean active = true;
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;
    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected Product() {}

    public Product(String name, String category, String brand, String description, String imageUrl,
                   BigDecimal price, int stockQuantity, String vendorName, String vendorDetails, boolean demoProduct) {
        this.name = name; this.category = category; this.brand = brand; this.description = description;
        this.imageUrl = imageUrl; this.price = price; this.stockQuantity = stockQuantity;
        this.vendorName = vendorName; this.vendorDetails = vendorDetails; this.demoProduct = demoProduct;
    }

    @jakarta.persistence.PrePersist
    void onCreate() { createdAt = updatedAt = Instant.now(); }
    @jakarta.persistence.PreUpdate
    void onUpdate() { updatedAt = Instant.now(); }

    public Long getId() { return id; }
    public String getName() { return name; }
    public String getCategory() { return category; }
    public String getBrand() { return brand; }
    public String getDescription() { return description; }
    public String getImageUrl() { return imageUrl; }
    public BigDecimal getPrice() { return price; }
    public int getStockQuantity() { return stockQuantity; }
    public String getVendorName() { return vendorName; }
    public String getVendorDetails() { return vendorDetails; }
    public Long getVendorProfileId() { return vendorProfileId; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
    public void assignVendorProfile(Long vendorProfileId) { this.vendorProfileId = vendorProfileId; }
    public void setSellerDetails(String name, String details) { this.vendorName = name; this.vendorDetails = details; }
    public boolean isDemoProduct() { return demoProduct; }
    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }

    public void reserveStock(int quantity) {
        if (quantity < 1 || quantity > stockQuantity) {
            throw new IllegalArgumentException("Requested quantity exceeds available stock");
        }
        stockQuantity -= quantity;
    }

    public void releaseStock(int quantity) {
        if (quantity < 1 || stockQuantity > Integer.MAX_VALUE - quantity) {
            throw new IllegalArgumentException("Invalid stock adjustment");
        }
        stockQuantity += quantity;
    }

    public void update(ProductRequest request) {
        name = request.name(); category = request.category(); brand = request.brand();
        description = request.description(); imageUrl = request.imageUrl(); price = request.price();
        stockQuantity = request.stockQuantity(); vendorName = request.vendorName();
        vendorDetails = request.vendorDetails();
        if (request.active() != null) active = request.active();
    }
}
