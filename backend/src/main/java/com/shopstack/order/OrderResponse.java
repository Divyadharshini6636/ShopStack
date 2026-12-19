package com.shopstack.order;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public record OrderResponse(
    Long id,
    String status,
    String paymentMethod,
    String fullName,
    String phone,
    String email,
    String address,
    String city,
    String state,
    String pincode,
    BigDecimal subtotal,
    BigDecimal deliveryCharge,
    BigDecimal total,
    Instant createdAt,
    List<Item> items
) {
    public record Item(Long productId, String productName, String brand, String imageUrl,
                       BigDecimal unitPrice, int quantity, BigDecimal lineTotal, String fulfillmentStatus) {}

    static OrderResponse from(CustomerOrder order) {
        List<Item> items = order.getItems().stream()
            .map(item -> new Item(item.getProductId(), item.getProductName(), item.getBrand(),
                item.getImageUrl(), item.getUnitPrice(), item.getQuantity(), item.getLineTotal(), item.getFulfillmentStatus()))
            .toList();
        return new OrderResponse(order.getId(), order.getStatus().name(), order.getPaymentMethod(),
            order.getFullName(), order.getPhone(), order.getEmail(), order.getAddress(),
            order.getCity(), order.getState(), order.getPincode(), order.getSubtotal(),
            order.getDeliveryCharge(), order.getTotal(), order.getCreatedAt(), items);
    }
}
