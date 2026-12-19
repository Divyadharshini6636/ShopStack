package com.shopstack.auth;

import java.nio.charset.StandardCharsets;
import java.util.Locale;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/** Opt-in first administrator setup. Disabled unless explicitly enabled by deployment configuration. */
@Component
public class AdministratorBootstrap implements ApplicationRunner {
    private final UserAccountRepository users;
    private final PasswordEncoder passwords;
    private final boolean enabled;
    private final String email;
    private final String fullName;
    private final String password;

    public AdministratorBootstrap(UserAccountRepository users, PasswordEncoder passwords,
            @Value("${shopstack.bootstrap-admin.enabled:false}") boolean enabled,
            @Value("${shopstack.bootstrap-admin.email:}") String email,
            @Value("${shopstack.bootstrap-admin.full-name:Marketplace Administrator}") String fullName,
            @Value("${shopstack.bootstrap-admin.password:}") String password) {
        this.users = users; this.passwords = passwords; this.enabled = enabled;
        this.email = email; this.fullName = fullName; this.password = password;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (!enabled) return;
        if (email.isBlank() || !email.trim().matches("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")
                || password.isBlank() || password.getBytes(StandardCharsets.UTF_8).length < 12
                || password.getBytes(StandardCharsets.UTF_8).length > 72 || fullName.isBlank()) {
            throw new IllegalStateException("First administrator bootstrap requires SHOPSTACK_BOOTSTRAP_ADMIN_EMAIL, SHOPSTACK_BOOTSTRAP_ADMIN_PASSWORD (12-72 UTF-8 bytes), and a full name");
        }
        if (users.existsByRole(UserRole.ADMINISTRATOR)) return;
        String normalized = email.trim().toLowerCase(Locale.ROOT);
        if (users.existsByEmailIgnoreCase(normalized)) {
            throw new IllegalStateException("First administrator email is already assigned to a non-administrator account");
        }
        users.saveAndFlush(new UserAccount(fullName.trim(), normalized, passwords.encode(password), UserRole.ADMINISTRATOR));
    }
}
