package com.shopstack.vendor;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record VendorAnalytics(long totalOrders, long pendingOrders, long completedOrders,
                              long lowStockProducts, BigDecimal revenue,
                              List<SalesPoint> trend, List<BestSeller> bestSellers) {
    public record SalesPoint(String period, BigDecimal revenue, long orders) {}
    public record BestSeller(Long productId, String productName, String imageUrl, long units, BigDecimal revenue) {}
}
