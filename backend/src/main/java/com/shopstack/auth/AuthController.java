package com.shopstack.auth;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class AuthController {
    private final AuthService auth;

    public AuthController(AuthService auth) { this.auth = auth; }

    @PostMapping("/api/auth/register")
    @ResponseStatus(HttpStatus.CREATED)
    public AuthResponse register(@Valid @RequestBody RegistrationRequest request) {
        return auth.register(request);
    }

    @PostMapping("/api/auth/register/vendor")
    @ResponseStatus(HttpStatus.CREATED)
    public AuthResponse registerVendor(@Valid @RequestBody VendorRegistrationRequest request) {
        return auth.registerVendor(request);
    }

    @org.springframework.web.bind.annotation.GetMapping("/api/admin/vendors")
    public java.util.List<VendorView> vendors() { return auth.allVendors(); }

    @org.springframework.web.bind.annotation.PatchMapping("/api/admin/vendors/{id}/review")
    public VendorView reviewVendor(@org.springframework.web.bind.annotation.PathVariable long id,
                                   @Valid @RequestBody VendorReviewRequest request, Authentication authentication) {
        return auth.reviewVendor(id, request, authentication);
    }

    @PostMapping("/api/auth/login")
    public AuthResponse login(@Valid @RequestBody LoginRequest request) {
        return auth.login(request);
    }

    @GetMapping("/api/users/me")
    public UserView currentUser(Authentication authentication) {
        return auth.currentUser(authentication);
    }
}
