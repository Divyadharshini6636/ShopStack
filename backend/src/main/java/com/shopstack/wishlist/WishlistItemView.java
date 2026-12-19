package com.shopstack.wishlist;

import java.math.BigDecimal;
import java.time.Instant;

public record WishlistItemView(Long id, Long productId, String productName, String category, String brand,
                               String imageUrl, BigDecimal price, int stockQuantity, Instant createdAt) {
    static WishlistItemView from(WishlistItem item) {
        var product = item.getProduct();
        return new WishlistItemView(item.getId(), product.getId(), product.getName(), product.getCategory(),
            product.getBrand(), product.getImageUrl(), product.getPrice(), product.getStockQuantity(), item.getCreatedAt());
    }
}
