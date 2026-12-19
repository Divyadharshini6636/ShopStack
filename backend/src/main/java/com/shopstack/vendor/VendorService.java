package com.shopstack.vendor;

import com.shopstack.auth.*;
import com.shopstack.order.*;
import com.shopstack.product.*;
import java.math.BigDecimal;
import java.util.List;
import java.util.Locale;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Map;
import java.util.TreeMap;
import java.util.HashMap;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class VendorService {
    private final VendorProfileRepository vendors;
    private final UserAccountRepository users;
    private final ProductRepository products;
    private final OrderItemRepository items;

    public VendorService(VendorProfileRepository vendors, UserAccountRepository users, ProductRepository products, OrderItemRepository items) {
        this.vendors = vendors; this.users = users; this.products = products; this.items = items;
    }

    @Transactional(readOnly = true)
    public VendorDashboardSummary summary(String email) {
        Long id = vendor(email).getId();
        List<Product> owned = products.findAllByVendorProfileIdOrderByIdDesc(id);
        List<OrderItem> sold = items.findAllByVendorProfileIdOrderByIdDesc(id);
        BigDecimal sales = sold.stream().filter(i -> !"CANCELLED".equals(i.getFulfillmentStatus()) && i.getOrder().getStatus() != OrderStatus.CANCELLED)
            .map(OrderItem::getLineTotal).reduce(BigDecimal.ZERO, BigDecimal::add);
        long totalOrders = sold.stream().map(item -> item.getOrder().getId()).distinct().count();
        long pendingOrders = sold.stream().filter(i -> i.getOrder().getStatus() != OrderStatus.CANCELLED && List.of("PLACED", "CONFIRMED", "PROCESSING").contains(i.getFulfillmentStatus()))
            .map(i -> i.getOrder().getId()).distinct().count();
        long completedOrders = sold.stream().filter(i -> i.getOrder().getStatus() != OrderStatus.CANCELLED && "DELIVERED".equals(i.getFulfillmentStatus()))
            .map(i -> i.getOrder().getId()).distinct().count();
        long lowStockProducts = owned.stream().filter(p -> p.isActive() && p.getStockQuantity() < 5).count();
        long totalUnitsSold = sold.stream().filter(i -> !"CANCELLED".equals(i.getFulfillmentStatus()) && i.getOrder().getStatus() != OrderStatus.CANCELLED)
            .mapToLong(OrderItem::getQuantity).sum();
        return new VendorDashboardSummary(owned.size(), owned.stream().mapToLong(Product::getStockQuantity).sum(),
            sold.size(), sold.stream().filter(i -> !List.of("DELIVERED", "CANCELLED").contains(i.getFulfillmentStatus())).count(), sales,
            totalOrders, pendingOrders, completedOrders, lowStockProducts, totalUnitsSold);
    }

    @Transactional(readOnly = true)
    public VendorAnalytics analytics(String email, String period, LocalDate from, LocalDate to) {
        Long id = vendor(email).getId();
        LocalDate today = LocalDate.now(ZoneOffset.UTC);
        String normalized = period == null ? "day" : period.trim().toLowerCase(Locale.ROOT);
        LocalDate start = from;
        if (start == null) start = switch (normalized) {
            case "week" -> today.minusWeeks(7).with(java.time.DayOfWeek.MONDAY);
            case "month" -> today.minusMonths(11).withDayOfMonth(1);
            default -> today.minusDays(6);
        };
        LocalDate end = to == null ? today : to;
        if (!List.of("day", "week", "month").contains(normalized))
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Period must be day, week or month");
        if (end.isBefore(start) || start.isBefore(today.minusYears(5)))
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid analytics date range");

        List<OrderItem> all = items.findAllByVendorProfileIdOrderByIdDesc(id);
        final LocalDate rangeStart = start;
        final LocalDate rangeEnd = end;
        List<OrderItem> filtered = all.stream().filter(item -> {
            LocalDate date = item.getOrder().getCreatedAt().atZone(ZoneOffset.UTC).toLocalDate();
            return !date.isBefore(rangeStart) && !date.isAfter(rangeEnd);
        }).toList();
        long totalOrders = filtered.stream().map(i -> i.getOrder().getId()).distinct().count();
        long pending = filtered.stream().filter(i -> List.of("PLACED", "PROCESSING").contains(i.getFulfillmentStatus())).map(i -> i.getOrder().getId()).distinct().count();
        long completed = filtered.stream().filter(i -> "DELIVERED".equals(i.getFulfillmentStatus())).map(i -> i.getOrder().getId()).distinct().count();
        BigDecimal revenue = filtered.stream().filter(i -> !"CANCELLED".equals(i.getFulfillmentStatus()) && i.getOrder().getStatus() != OrderStatus.CANCELLED)
            .map(OrderItem::getLineTotal).reduce(BigDecimal.ZERO, BigDecimal::add);

        Map<LocalDate, BigDecimal> revenueByPeriod = new TreeMap<>();
        Map<LocalDate, java.util.Set<Long>> ordersByPeriod = new TreeMap<>();
        for (OrderItem item : filtered) {
            if ("CANCELLED".equals(item.getFulfillmentStatus()) || item.getOrder().getStatus() == OrderStatus.CANCELLED) continue;
            LocalDate date = item.getOrder().getCreatedAt().atZone(ZoneOffset.UTC).toLocalDate();
            LocalDate bucket = switch (normalized) {
                case "week" -> date.with(java.time.DayOfWeek.MONDAY);
                case "month" -> date.withDayOfMonth(1);
                default -> date;
            };
            revenueByPeriod.merge(bucket, item.getLineTotal(), BigDecimal::add);
            ordersByPeriod.computeIfAbsent(bucket, ignored -> new java.util.HashSet<>()).add(item.getOrder().getId());
        }
        List<VendorAnalytics.SalesPoint> trend = revenueByPeriod.entrySet().stream().map(entry ->
            new VendorAnalytics.SalesPoint(entry.getKey().toString(), entry.getValue(), ordersByPeriod.get(entry.getKey()).size())).toList();
        Map<Long, VendorAnalytics.BestSeller> sellers = new HashMap<>();
        for (OrderItem item : filtered) {
            if ("CANCELLED".equals(item.getFulfillmentStatus()) || item.getOrder().getStatus() == OrderStatus.CANCELLED) continue;
            sellers.compute(item.getProductId(), (productId, old) -> old == null
                ? new VendorAnalytics.BestSeller(productId, item.getProductName(), item.getImageUrl(), item.getQuantity(), item.getLineTotal())
                : new VendorAnalytics.BestSeller(productId, old.productName(), old.imageUrl(), old.units() + item.getQuantity(), old.revenue().add(item.getLineTotal())));
        }
        List<VendorAnalytics.BestSeller> best = sellers.values().stream().sorted(Comparator.comparingLong(VendorAnalytics.BestSeller::units).reversed()).limit(5).toList();
        long lowStock = products.findAllByVendorProfileIdOrderByIdDesc(id).stream().filter(p -> p.isActive() && p.getStockQuantity() < 5).count();
        return new VendorAnalytics(totalOrders, pending, completed, lowStock, revenue, trend, best);
    }

    @Transactional(readOnly = true)
    public List<VendorNotification> notifications(String email) {
        Long id = vendor(email).getId();
        List<VendorNotification> result = new ArrayList<>();
        for (Product product : products.findAllByVendorProfileIdOrderByIdDesc(id)) {
            if (product.isActive() && product.getStockQuantity() < 5) {
                result.add(new VendorNotification("stock-" + product.getId(), "LOW_STOCK", "Low stock alert",
                    product.getName() + " has " + product.getStockQuantity() + " unit(s) remaining.", product.getUpdatedAt()));
            }
        }
        for (OrderItem item : items.findAllByVendorProfileIdOrderByIdDesc(id).stream().limit(30).toList()) {
            result.add(new VendorNotification("order-" + item.getId(), "ORDER", "Order #" + item.getOrder().getId(),
                item.getQuantity() + " × " + item.getProductName() + " · " + item.getFulfillmentStatus(), item.getFulfillmentUpdatedAt()));
        }
        return result.stream().sorted(Comparator.comparing(VendorNotification::createdAt).reversed()).limit(50).toList();
    }

    @Transactional(readOnly = true)
    public List<Product> products(String email) { return products.findAllByVendorProfileIdOrderByIdDesc(vendor(email).getId()); }

    @Transactional
    public Product createProduct(String email, ProductRequest request) {
        VendorProfile profile = vendor(email);
        Product product = new Product(request.name(), request.category(), request.brand(), request.description(), request.imageUrl(),
            request.price(), request.stockQuantity(), profile.getBusinessName(), profile.getBusinessAddress(), false);
        if (request.active() != null) product.setActive(request.active());
        product.assignVendorProfile(profile.getId());
        return products.save(product);
    }

    @Transactional
    public Product updateProduct(String email, Long productId, ProductRequest request) {
        VendorProfile profile = vendor(email);
        Product product = ownedProduct(productId, profile.getId());
        product.update(request);
        product.setSellerDetails(profile.getBusinessName(), profile.getBusinessAddress());
        return products.save(product);
    }

    @Transactional
    public void deleteProduct(String email, Long productId) {
        VendorProfile profile = vendor(email);
        if (items.existsByProductId(productId)) throw new ResponseStatusException(HttpStatus.CONFLICT,
            "Products in existing orders cannot be deleted; set their stock to zero instead");
        products.delete(ownedProduct(productId, profile.getId()));
    }

    @Transactional(readOnly = true)
    public List<VendorOrderItemView> orders(String email) {
        return items.findAllByVendorProfileIdOrderByIdDesc(vendor(email).getId()).stream().map(VendorOrderItemView::from).toList();
    }

    @Transactional
    public VendorOrderItemView updateFulfillment(String email, Long itemId, String next) {
        VendorProfile profile = vendor(email);
        OrderItem item = items.findByIdAndVendorProfileId(itemId, profile.getId())
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Seller order item not found"));
        String current = item.getFulfillmentStatus();
        boolean valid = switch (current) {
            case "PLACED" -> List.of("CONFIRMED", "CANCELLED").contains(next);
            case "CONFIRMED" -> List.of("PROCESSING", "CANCELLED").contains(next);
            case "PROCESSING" -> List.of("SHIPPED", "CANCELLED").contains(next);
            case "SHIPPED" -> "DELIVERED".equals(next);
            default -> false;
        };
        if (!valid) throw new ResponseStatusException(HttpStatus.CONFLICT, "Fulfillment status cannot move from " + current + " to " + next);
        if ("CANCELLED".equals(next)) {
            products.findByIdAndVendorProfileId(item.getProductId(), profile.getId()).ifPresent(product -> product.releaseStock(item.getQuantity()));
        }
        item.setFulfillmentStatus(next);
        return VendorOrderItemView.from(item);
    }

    @Transactional(readOnly = true)
    public VendorView profile(String email) { return VendorView.from(vendor(email)); }

    @Transactional(readOnly = true)
    public void requireApprovedVendor(String email) { vendor(email); }

    @Transactional
    public VendorView updateProfile(String email, VendorProfileUpdateRequest request) {
        VendorProfile p = vendor(email);
        p.updateProfile(request.businessName().trim(), request.businessType().trim(), request.contactPhone().trim(), request.businessAddress().trim(), request.businessDescription(), request.logoUrl());
        products.findAllByVendorProfileIdOrderByIdDesc(p.getId()).forEach(product -> product.setSellerDetails(p.getBusinessName(), p.getBusinessAddress()));
        return VendorView.from(p);
    }

    private Product ownedProduct(Long productId, Long vendorId) {
        return products.findByIdAndVendorProfileId(productId, vendorId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Seller product not found"));
    }

    private VendorProfile vendor(String email) {
        UserAccount user = users.findByEmailIgnoreCase(email.trim().toLowerCase(Locale.ROOT))
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Seller account not found"));
        VendorProfile profile = vendors.findByUser_Id(user.getId())
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.FORBIDDEN, "Seller profile is unavailable"));
        if (profile.getStatus() != VendorApplicationStatus.APPROVED)
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Seller application is not approved");
        return profile;
    }
}
