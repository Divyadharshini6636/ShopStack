package com.shopstack.vendor;

import java.math.BigDecimal;

public record VendorDashboardSummary(long productCount, long unitsInStock, long orderItemCount,
                                     long openOrderItems, BigDecimal sales, long totalOrders,
                                     long pendingOrders, long completedOrders, long lowStockProducts, long totalUnitsSold) {
    public VendorDashboardSummary(long productCount, long unitsInStock, long orderItemCount,
                                  long openOrderItems, BigDecimal sales) {
        this(productCount, unitsInStock, orderItemCount, openOrderItems, sales, 0, 0, 0, 0, 0);
    }
}
