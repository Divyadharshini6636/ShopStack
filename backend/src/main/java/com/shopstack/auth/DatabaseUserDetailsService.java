package com.shopstack.auth;

import org.springframework.security.core.userdetails.User;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

@Service
public class DatabaseUserDetailsService implements UserDetailsService {
    private final UserAccountRepository users;
    private final VendorProfileRepository vendors;

    public DatabaseUserDetailsService(UserAccountRepository users, VendorProfileRepository vendors) { this.users = users; this.vendors = vendors; }

    @Override
    public UserDetails loadUserByUsername(String email) throws UsernameNotFoundException {
        UserAccount account = users.findByEmailIgnoreCase(email.trim())
            .orElseThrow(() -> new UsernameNotFoundException("Account not found"));
        boolean vendorApproved = account.getRole() != UserRole.VENDOR || vendors.findByUser_Id(account.getId())
            .map(profile -> profile.getStatus() == VendorApplicationStatus.APPROVED).orElse(false);
        return User.withUsername(account.getEmail())
            .password(account.getPasswordHash())
            .authorities(vendorApproved ? "ROLE_" + account.getRole().name() : "ROLE_UNAPPROVED_VENDOR")
            .disabled(!account.isEnabled())
            .build();
    }
}
