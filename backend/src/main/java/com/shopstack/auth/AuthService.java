package com.shopstack.auth;

import java.nio.charset.StandardCharsets;
import java.util.Locale;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class AuthService {
    private final UserAccountRepository users;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final JwtTokenService tokens;
    private final VendorProfileRepository vendors;

    public AuthService(UserAccountRepository users, PasswordEncoder passwordEncoder,
                       AuthenticationManager authenticationManager, JwtTokenService tokens, VendorProfileRepository vendors) {
        this.users = users;
        this.passwordEncoder = passwordEncoder;
        this.authenticationManager = authenticationManager;
        this.tokens = tokens;
        this.vendors = vendors;
    }

    @Transactional
    public AuthResponse registerVendor(VendorRegistrationRequest request) {
        if (request.password().getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Password must not exceed 72 UTF-8 bytes");
        }
        String email = normalizeEmail(request.email());
        if (users.existsByEmailIgnoreCase(email)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "An account with this email already exists");
        }
        try {
            UserAccount account = users.saveAndFlush(new UserAccount(request.fullName().trim(), email,
                passwordEncoder.encode(request.password()), UserRole.VENDOR));
            VendorProfile profile = vendors.save(new VendorProfile(account, request.businessName().trim(), request.businessType().trim(),
                request.contactPhone().trim(), request.businessAddress().trim()));
            return tokenResponse(account, profile);
        } catch (DataIntegrityViolationException duplicate) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "An account with this email already exists");
        }
    }

    @Transactional(readOnly = true)
    public java.util.List<VendorView> pendingVendors() {
        return vendors.findAllByStatusOrderByIdAsc(VendorApplicationStatus.PENDING).stream().map(VendorView::from).toList();
    }

    @Transactional(readOnly = true)
    public java.util.List<VendorView> allVendors() {
        return vendors.findAll().stream().map(VendorView::from).toList();
    }

    @Transactional
    public VendorView reviewVendor(long vendorId, VendorReviewRequest request, Authentication authentication) {
        if (request.status() == VendorApplicationStatus.PENDING)
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Review status must be APPROVED or REJECTED");
        VendorProfile profile = vendors.findById(vendorId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Seller application not found"));
        try {
            UserAccount reviewer = users.findByEmailIgnoreCase(normalizeEmail(authentication.getName()))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Administrator account not found"));
            profile.review(request.status(), reviewer.getId(), request.note());
            return VendorView.from(profile);
        } catch (IllegalStateException | IllegalArgumentException invalidTransition) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, invalidTransition.getMessage());
        }
    }

    @Transactional
    public AuthResponse register(RegistrationRequest request) {
        if (request.role() != null && request.role() != UserRole.CUSTOMER) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Public registration is limited to the CUSTOMER role");
        }
        if (request.password().getBytes(StandardCharsets.UTF_8).length > 72) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Password must not exceed 72 UTF-8 bytes");
        }
        String email = normalizeEmail(request.email());
        if (users.existsByEmailIgnoreCase(email)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "An account with this email already exists");
        }
        UserAccount saved;
        try {
            saved = users.saveAndFlush(new UserAccount(request.fullName().trim(), email,
                passwordEncoder.encode(request.password()), UserRole.CUSTOMER));
        } catch (DataIntegrityViolationException duplicate) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "An account with this email already exists");
        }
        return tokenResponse(saved);
    }

    @Transactional(readOnly = true)
    public AuthResponse login(LoginRequest request) {
        String email = normalizeEmail(request.email());
        try {
            authenticationManager.authenticate(new UsernamePasswordAuthenticationToken(email, request.password()));
        } catch (AuthenticationException exception) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid email or password");
        }
        UserAccount account = users.findByEmailIgnoreCase(email)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid email or password"));
        return tokenResponse(account);
    }

    @Transactional(readOnly = true)
    public UserView currentUser(Authentication authentication) {
        return users.findByEmailIgnoreCase(normalizeEmail(authentication.getName()))
            .map(account -> UserView.from(account, vendors.findByUser_Id(account.getId()).orElse(null)))
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Account not found"));
    }

    private AuthResponse tokenResponse(UserAccount account) {
        VendorProfile vendor = account.getRole() == UserRole.VENDOR ? vendors.findByUser_Id(account.getId()).orElse(null) : null;
        return tokenResponse(account, vendor);
    }

    private AuthResponse tokenResponse(UserAccount account, VendorProfile vendor) {
        JwtTokenService.IssuedToken token = tokens.issue(account, vendor == null || vendor.getStatus() == VendorApplicationStatus.APPROVED);
        return new AuthResponse(token.value(), "Bearer", token.expiresAt(), UserView.from(account, vendor));
    }

    private String normalizeEmail(String email) { return email.trim().toLowerCase(Locale.ROOT); }
}
