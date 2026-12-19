package com.shopstack.auth;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Instant;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.web.server.ResponseStatusException;

class AuthServiceTest {
    private UserAccountRepository users;
    private AuthenticationManager manager;
    private JwtTokenService tokenService;
    private VendorProfileRepository vendors;
    private BCryptPasswordEncoder encoder;
    private AuthService service;

    @BeforeEach
    void setup() {
        users = org.mockito.Mockito.mock(UserAccountRepository.class);
        manager = org.mockito.Mockito.mock(AuthenticationManager.class);
        tokenService = org.mockito.Mockito.mock(JwtTokenService.class);
        vendors = org.mockito.Mockito.mock(VendorProfileRepository.class);
        encoder = new BCryptPasswordEncoder(4);
        service = new AuthService(users, encoder, manager, tokenService, vendors);
        when(tokenService.issue(any(), org.mockito.ArgumentMatchers.anyBoolean())).thenReturn(new JwtTokenService.IssuedToken("test-token", Instant.now().plusSeconds(300)));
    }

    @Test
    void vendorRegistrationCreatesPendingVendorAndHashesPassword() {
        when(users.existsByEmailIgnoreCase("seller@example.com")).thenReturn(false);
        when(users.saveAndFlush(any(UserAccount.class))).thenAnswer(call -> call.getArgument(0));
        when(vendors.save(any(VendorProfile.class))).thenAnswer(call -> call.getArgument(0));
        AuthResponse response = service.registerVendor(new VendorRegistrationRequest("Seller", "SELLER@example.com",
            "a-strong-password", "Green Market", "Retail", "+91 9876543210", "12 Market Road, Chennai"));
        org.mockito.ArgumentCaptor<UserAccount> account = org.mockito.ArgumentCaptor.forClass(UserAccount.class);
        verify(users).saveAndFlush(account.capture());
        org.mockito.ArgumentCaptor<VendorProfile> profile = org.mockito.ArgumentCaptor.forClass(VendorProfile.class);
        verify(vendors).save(profile.capture());
        assertEquals(UserRole.VENDOR, account.getValue().getRole());
        assertNotEquals("a-strong-password", account.getValue().getPasswordHash());
        assertEquals(VendorApplicationStatus.PENDING, profile.getValue().getStatus());
        assertEquals(VendorApplicationStatus.PENDING, response.user().sellerStatus());
    }

    @Test
    void vendorCannotBeReviewedWithPendingAsDecision() {
        ResponseStatusException error = assertThrows(ResponseStatusException.class, () ->
            service.reviewVendor(1, new VendorReviewRequest(VendorApplicationStatus.PENDING, null), null));
        assertEquals(HttpStatus.BAD_REQUEST, error.getStatusCode());
    }

    @Test
    void administratorApprovalChangesPendingSellerStatusOnlyOnce() {
        UserAccount seller = new UserAccount("Seller", "seller@example.com", "hash", UserRole.VENDOR);
        org.springframework.test.util.ReflectionTestUtils.setField(seller, "id", 12L);
        VendorProfile profile = new VendorProfile(seller, "Green Market", "Retail", "+91 9876543210", "12 Market Road");
        org.springframework.test.util.ReflectionTestUtils.setField(profile, "id", 42L);
        UserAccount administrator = new UserAccount("Admin", "admin@example.com", "hash", UserRole.ADMINISTRATOR);
        org.springframework.test.util.ReflectionTestUtils.setField(administrator, "id", 7L);
        when(vendors.findById(42L)).thenReturn(Optional.of(profile));
        when(users.findByEmailIgnoreCase("admin@example.com")).thenReturn(Optional.of(administrator));
        var authentication = new org.springframework.security.authentication.UsernamePasswordAuthenticationToken(
            "admin@example.com", "", java.util.List.of());

        VendorView result = service.reviewVendor(42L, new VendorReviewRequest(VendorApplicationStatus.APPROVED, "Verified"), authentication);
        assertEquals(VendorApplicationStatus.APPROVED, result.status());
        ResponseStatusException conflict = assertThrows(ResponseStatusException.class, () -> service.reviewVendor(
            42L, new VendorReviewRequest(VendorApplicationStatus.REJECTED, "Changed mind"), authentication));
        assertEquals(HttpStatus.CONFLICT, conflict.getStatusCode());
    }

    @Test
    void registrationHashesPasswordAndAlwaysCreatesCustomer() {
        when(users.existsByEmailIgnoreCase("shopper@example.com")).thenReturn(false);
        when(users.saveAndFlush(any(UserAccount.class))).thenAnswer(call -> call.getArgument(0));

        AuthResponse result = service.register(new RegistrationRequest("Shopper", "Shopper@Example.com", "a-strong-password", null));

        org.mockito.ArgumentCaptor<UserAccount> saved = org.mockito.ArgumentCaptor.forClass(UserAccount.class);
        verify(users).saveAndFlush(saved.capture());
        assertEquals(UserRole.CUSTOMER, saved.getValue().getRole());
        assertNotEquals("a-strong-password", saved.getValue().getPasswordHash());
        assertEquals(true, encoder.matches("a-strong-password", saved.getValue().getPasswordHash()));
        assertEquals(UserRole.CUSTOMER, result.user().role());
        assertEquals("shopper@example.com", result.user().email());
    }

    @Test
    void publicRegistrationRejectsPrivilegedRole() {
        ResponseStatusException error = assertThrows(ResponseStatusException.class, () ->
            service.register(new RegistrationRequest("Admin", "admin@example.com", "a-strong-password", UserRole.ADMINISTRATOR)));
        assertEquals(HttpStatus.FORBIDDEN, error.getStatusCode());
        verify(users, never()).saveAndFlush(any());
    }

    @Test
    void loginReturnsTokenForAuthenticatedAccount() {
        UserAccount account = new UserAccount("Shopper", "shopper@example.com", encoder.encode("a-strong-password"), UserRole.CUSTOMER);
        when(users.findByEmailIgnoreCase("shopper@example.com")).thenReturn(Optional.of(account));

        AuthResponse result = service.login(new LoginRequest("SHOPPER@example.com", "a-strong-password"));

        assertEquals("Bearer", result.tokenType());
        assertEquals("test-token", result.accessToken());
        verify(manager).authenticate(any());
    }

    @Test
    void invalidLoginCredentialsReturnUnauthorized() {
        when(manager.authenticate(any())).thenThrow(new BadCredentialsException("bad credentials"));
        ResponseStatusException error = assertThrows(ResponseStatusException.class, () ->
            service.login(new LoginRequest("shopper@example.com", "wrong-password")));
        assertEquals(HttpStatus.UNAUTHORIZED, error.getStatusCode());
    }
}
