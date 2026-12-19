package com.shopstack.admin;

import com.shopstack.auth.*;
import com.shopstack.order.OrderRepository;
import com.shopstack.product.ProductRepository;
import java.math.BigDecimal;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class AdminService {
    private final UserAccountRepository users;
    private final VendorProfileRepository vendors;
    private final ProductRepository products;
    private final OrderRepository orders;
    public AdminService(UserAccountRepository users, VendorProfileRepository vendors, ProductRepository products, OrderRepository orders) {
        this.users = users; this.vendors = vendors; this.products = products; this.orders = orders;
    }
    @Transactional(readOnly = true)
    public MarketplaceOverview overview() {
        var allOrders = orders.findAllByOrderByCreatedAtDesc();
        return new MarketplaceOverview(users.countByRole(UserRole.CUSTOMER),
            vendors.countByStatus(VendorApplicationStatus.PENDING), vendors.countByStatus(VendorApplicationStatus.APPROVED),
            products.count(), allOrders.size(), allOrders.stream().filter(o -> o.getStatus() != com.shopstack.order.OrderStatus.CANCELLED)
                .map(o -> o.getTotal()).reduce(BigDecimal.ZERO, BigDecimal::add));
    }
    @Transactional(readOnly = true)
    public List<AdminCustomerView> customers() { return users.findAllByRoleOrderByCreatedAtDesc(UserRole.CUSTOMER).stream().map(AdminCustomerView::from).toList(); }
    @Transactional
    public AdminCustomerView setCustomerEnabled(Long id, boolean enabled) {
        UserAccount customer = users.findById(id).filter(u -> u.getRole() == UserRole.CUSTOMER)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Customer not found"));
        customer.setEnabled(enabled);
        return AdminCustomerView.from(customer);
    }
    @Transactional
    public VendorView setCommission(Long profileId, BigDecimal rate) {
        VendorProfile vendor = vendors.findById(profileId).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Seller not found"));
        vendor.setCommissionRate(rate);
        return VendorView.from(vendor);
    }
}
