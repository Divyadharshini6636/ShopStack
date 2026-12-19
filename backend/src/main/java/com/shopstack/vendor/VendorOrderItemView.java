package com.shopstack.vendor;

import com.shopstack.order.OrderItem;
import java.math.BigDecimal;
import java.time.Instant;

public record VendorOrderItemView(Long itemId, Long orderId, Instant orderDate, String customerName,
    String productName, String imageUrl, int quantity, BigDecimal unitPrice, BigDecimal lineTotal,
    String orderStatus, String fulfillmentStatus, String paymentMethod, String customerPhone, String deliveryAddress,
    String deliveryCity, String deliveryState, String deliveryPincode) {
    static VendorOrderItemView from(OrderItem item) {
        return new VendorOrderItemView(item.getId(), item.getOrder().getId(), item.getOrder().getCreatedAt(),
            item.getOrder().getFullName(), item.getProductName(), item.getImageUrl(), item.getQuantity(),
            item.getUnitPrice(), item.getLineTotal(), item.getOrder().getStatus().name(), item.getFulfillmentStatus(), item.getOrder().getPaymentMethod(),
            item.getOrder().getPhone(), item.getOrder().getAddress(), item.getOrder().getCity(), item.getOrder().getState(), item.getOrder().getPincode());
    }
}
