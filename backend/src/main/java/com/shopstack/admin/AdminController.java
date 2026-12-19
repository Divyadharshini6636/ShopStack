package com.shopstack.admin;

import com.shopstack.auth.VendorView;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/admin")
public class AdminController {
    private final AdminService service;
    public AdminController(AdminService service) { this.service = service; }
    @GetMapping("/overview") public MarketplaceOverview overview() { return service.overview(); }
    @GetMapping("/customers") public List<AdminCustomerView> customers() { return service.customers(); }
    @PatchMapping("/customers/{id}/enabled")
    public AdminCustomerView setEnabled(@PathVariable Long id, @Valid @RequestBody UpdateCustomerEnabledRequest request) {
        return service.setCustomerEnabled(id, request.enabled());
    }
    @PatchMapping("/vendors/{id}/commission")
    public VendorView commission(@PathVariable Long id, @Valid @RequestBody CommissionRequest request) {
        return service.setCommission(id, request.commissionRate());
    }
}
