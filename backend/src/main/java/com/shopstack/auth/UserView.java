package com.shopstack.auth;

public record UserView(Long id, String fullName, String email, UserRole role, VendorApplicationStatus sellerStatus,
                       String businessName) {
    static UserView from(UserAccount account) { return from(account, null); }
    static UserView from(UserAccount account, VendorProfile vendor) {
        return new UserView(account.getId(), account.getFullName(), account.getEmail(), account.getRole(),
            vendor == null ? null : vendor.getStatus(), vendor == null ? null : vendor.getBusinessName());
    }
}
