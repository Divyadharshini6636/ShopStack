package com.shopstack.admin;

import java.math.BigDecimal;

public record MarketplaceOverview(long customerCount, long pendingSellerApplications, long approvedSellers,
    long productCount, long orderCount, BigDecimal grossOrderValue) {}
