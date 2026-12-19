package com.shopstack.auth;

import java.time.Instant;

public record VendorView(Long id, Long userId, String fullName, String email, String businessName,
                         String businessType, String contactPhone, String businessAddress, String businessDescription, String logoUrl,
                         VendorApplicationStatus status, java.math.BigDecimal commissionRate, Instant reviewedAt, Long reviewedBy, String reviewNote) {
    public static VendorView from(VendorProfile p) {
        return new VendorView(p.getId(), p.getUser().getId(), p.getUser().getFullName(), p.getUser().getEmail(),
            p.getBusinessName(), p.getBusinessType(), p.getContactPhone(), p.getBusinessAddress(), p.getBusinessDescription(), p.getLogoUrl(), p.getStatus(), p.getCommissionRate(),
            p.getReviewedAt(), p.getReviewedBy(), p.getReviewNote());
    }
}
