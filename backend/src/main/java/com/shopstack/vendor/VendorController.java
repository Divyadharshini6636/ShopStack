package com.shopstack.vendor;

import com.shopstack.auth.VendorProfileUpdateRequest;
import com.shopstack.auth.VendorView;
import com.shopstack.order.UpdateFulfillmentRequest;
import com.shopstack.product.Product;
import com.shopstack.product.ProductRequest;
import jakarta.validation.Valid;
import java.util.List;
import java.time.LocalDate;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/vendor")
public class VendorController {
    private final VendorService service;
    public VendorController(VendorService service) { this.service = service; }

    @GetMapping("/dashboard") public VendorDashboardSummary dashboard(Authentication auth) { return service.summary(auth.getName()); }
    @GetMapping("/analytics") public VendorAnalytics analytics(Authentication auth,
        @RequestParam(defaultValue = "day") String period,
        @RequestParam(required = false) LocalDate from,
        @RequestParam(required = false) LocalDate to) { return service.analytics(auth.getName(), period, from, to); }
    @GetMapping("/notifications") public List<VendorNotification> notifications(Authentication auth) { return service.notifications(auth.getName()); }
    @GetMapping("/products") public List<Product> products(Authentication auth) { return service.products(auth.getName()); }
    @PostMapping("/products") @ResponseStatus(HttpStatus.CREATED)
    public Product create(Authentication auth, @Valid @RequestBody ProductRequest body) { return service.createProduct(auth.getName(), body); }
    @PutMapping("/products/{id}")
    public Product update(Authentication auth, @PathVariable Long id, @Valid @RequestBody ProductRequest body) { return service.updateProduct(auth.getName(), id, body); }
    @DeleteMapping("/products/{id}") @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(Authentication auth, @PathVariable Long id) { service.deleteProduct(auth.getName(), id); }
    @GetMapping("/orders") public List<VendorOrderItemView> orders(Authentication auth) { return service.orders(auth.getName()); }
    @PatchMapping("/order-items/{id}/status")
    public VendorOrderItemView fulfillment(Authentication auth, @PathVariable Long id, @Valid @RequestBody UpdateFulfillmentRequest body) {
        return service.updateFulfillment(auth.getName(), id, body.status().trim().toUpperCase(java.util.Locale.ROOT));
    }
    @GetMapping("/profile") public VendorView profile(Authentication auth) { return service.profile(auth.getName()); }
    @PutMapping("/profile") public VendorView updateProfile(Authentication auth, @Valid @RequestBody VendorProfileUpdateRequest body) {
        return service.updateProfile(auth.getName(), body);
    }
}
