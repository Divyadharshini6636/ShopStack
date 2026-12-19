package com.shopstack.wishlist;

import com.shopstack.auth.UserAccount;
import com.shopstack.product.Product;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.time.Instant;

@Entity
@Table(name = "wishlist_items", uniqueConstraints =
    @UniqueConstraint(name = "uk_wishlist_customer_product", columnNames = {"customer_id", "product_id"}))
public class WishlistItem {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "customer_id", nullable = false)
    private UserAccount customer;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "product_id", nullable = false)
    private Product product;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected WishlistItem() {}

    public WishlistItem(UserAccount customer, Product product) {
        this.customer = customer;
        this.product = product;
        this.createdAt = Instant.now();
    }

    @jakarta.persistence.PrePersist
    void onCreate() { if (createdAt == null) createdAt = Instant.now(); }

    public Long getId() { return id; }
    public UserAccount getCustomer() { return customer; }
    public Product getProduct() { return product; }
    public Instant getCreatedAt() { return createdAt; }
}
