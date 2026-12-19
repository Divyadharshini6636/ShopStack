package com.shopstack.admin;

import com.shopstack.auth.UserAccount;
import java.time.Instant;

public record AdminCustomerView(Long id, String fullName, String email, boolean enabled, Instant createdAt) {
    static AdminCustomerView from(UserAccount u) { return new AdminCustomerView(u.getId(), u.getFullName(), u.getEmail(), u.isEnabled(), u.getCreatedAt()); }
}
