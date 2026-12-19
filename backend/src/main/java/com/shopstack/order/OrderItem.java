package com.shopstack.order;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "order_items")
public class OrderItem {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "order_id", nullable = false)
    private CustomerOrder order;

    @Column(name = "product_id", nullable = false)
    private Long productId;
    @Column(name = "vendor_profile_id")
    private Long vendorProfileId;
    @Column(name = "fulfillment_status", nullable = false, length = 24)
    private String fulfillmentStatus = "PLACED";
    @Column(name = "fulfillment_updated_at", nullable = false)
    private Instant fulfillmentUpdatedAt = Instant.now();
    @Column(name = "product_name", nullable = false, length = 160)
    private String productName;
    @Column(nullable = false, length = 120)
    private String brand;
    @Column(name = "image_url", nullable = false, length = 1000)
    private String imageUrl;
    @Column(name = "unit_price", nullable = false, precision = 12, scale = 2)
    private BigDecimal unitPrice;
    @Column(nullable = false)
    private int quantity;
    @Column(name = "line_total", nullable = false, precision = 12, scale = 2)
    private BigDecimal lineTotal;

    protected OrderItem() {}

    public OrderItem(Long productId, String productName, String brand, String imageUrl,
                     BigDecimal unitPrice, int quantity) {
        this(productId, null, productName, brand, imageUrl, unitPrice, quantity);
    }

    public OrderItem(Long productId, Long vendorProfileId, String productName, String brand, String imageUrl,
                     BigDecimal unitPrice, int quantity) {
        this.productId = productId;
        this.vendorProfileId = vendorProfileId;
        this.productName = productName;
        this.brand = brand;
        this.imageUrl = imageUrl;
        this.unitPrice = unitPrice;
        this.quantity = quantity;
        this.lineTotal = unitPrice.multiply(BigDecimal.valueOf(quantity));
    }

    void setOrder(CustomerOrder order) { this.order = order; }
    public Long getId() { return id; }
    public CustomerOrder getOrder() { return order; }
    public Long getProductId() { return productId; }
    public Long getVendorProfileId() { return vendorProfileId; }
    public String getFulfillmentStatus() { return fulfillmentStatus; }
    public Instant getFulfillmentUpdatedAt() { return fulfillmentUpdatedAt; }
    public void setFulfillmentStatus(String status) { this.fulfillmentStatus = status; this.fulfillmentUpdatedAt = Instant.now(); }
    public String getProductName() { return productName; }
    public String getBrand() { return brand; }
    public String getImageUrl() { return imageUrl; }
    public BigDecimal getUnitPrice() { return unitPrice; }
    public int getQuantity() { return quantity; }
    public BigDecimal getLineTotal() { return lineTotal; }
}
