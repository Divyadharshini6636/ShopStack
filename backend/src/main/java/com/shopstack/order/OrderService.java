package com.shopstack.order;

import com.shopstack.auth.UserAccount;
import com.shopstack.auth.UserAccountRepository;
import com.shopstack.product.Product;
import com.shopstack.product.ProductRepository;
import java.math.BigDecimal;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class OrderService {
    private static final BigDecimal DELIVERY_CHARGE = new BigDecimal("5.00");

    private final ProductRepository products;
    private final UserAccountRepository users;
    private final OrderRepository orders;

    public OrderService(ProductRepository products, UserAccountRepository users, OrderRepository orders) {
        this.products = products;
        this.users = users;
        this.orders = orders;
    }

    @Transactional
    public OrderResponse create(String authenticatedEmail, CreateOrderRequest request) {
        UserAccount customer = findCustomer(authenticatedEmail);
        List<CreateOrderRequest.OrderLineRequest> requestedItems = request.items();
        Set<Long> productIds = new HashSet<>();
        for (CreateOrderRequest.OrderLineRequest item : requestedItems) {
            if (!productIds.add(item.productId())) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Each product may appear only once in an order");
            }
        }

        List<Product> lockedProducts = products.findAllByIdsForUpdate(productIds);
        Map<Long, Product> productsById = new HashMap<>();
        lockedProducts.forEach(product -> productsById.put(product.getId(), product));
        if (productsById.size() != productIds.size()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "One or more products are no longer available");
        }

        BigDecimal subtotal = BigDecimal.ZERO;
        for (CreateOrderRequest.OrderLineRequest item : requestedItems) {
            Product product = productsById.get(item.productId());
            if (product.getStockQuantity() < item.quantity()) {
                throw new ResponseStatusException(HttpStatus.CONFLICT,
                    product.getName() + " has only " + product.getStockQuantity() + " item(s) available");
            }
            subtotal = subtotal.add(product.getPrice().multiply(BigDecimal.valueOf(item.quantity())));
        }

        BigDecimal total = subtotal.add(DELIVERY_CHARGE);
        if (subtotal.precision() > 12 || total.precision() > 12) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Order total exceeds the supported amount");
        }

        CustomerOrder order = new CustomerOrder(customer, request, subtotal, DELIVERY_CHARGE, total);
        for (CreateOrderRequest.OrderLineRequest item : requestedItems) {
            Product product = productsById.get(item.productId());
            product.reserveStock(item.quantity());
            order.addItem(new OrderItem(product.getId(), product.getVendorProfileId(), product.getName(), product.getBrand(),
                product.getImageUrl(), product.getPrice(), item.quantity()));
        }

        return OrderResponse.from(orders.save(order));
    }

    @Transactional(readOnly = true)
    public OrderResponse get(String authenticatedEmail, Long orderId) {
        UserAccount customer = findCustomer(authenticatedEmail);
        return orders.findByIdAndCustomer_Id(orderId, customer.getId())
            .map(OrderResponse::from)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Order not found"));
    }

    @Transactional(readOnly = true)
    public List<OrderResponse> list(String authenticatedEmail) {
        UserAccount customer = findCustomer(authenticatedEmail);
        return orders.findAllByCustomer_IdOrderByCreatedAtDesc(customer.getId()).stream()
            .map(OrderResponse::from)
            .toList();
    }

    @Transactional(readOnly = true)
    public List<OrderResponse> listAll() {
        return orders.findAllByOrderByCreatedAtDesc().stream()
            .map(OrderResponse::from)
            .toList();
    }

    @Transactional(readOnly = true)
    public OrderResponse getForAdministrator(Long orderId) {
        return orders.findById(orderId)
            .map(OrderResponse::from)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Order not found"));
    }

    @Transactional
    public OrderResponse updateStatus(Long orderId, OrderStatus nextStatus) {
        CustomerOrder order = orders.findByIdForUpdate(orderId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Order not found"));
        if (order.getStatus() == nextStatus) return OrderResponse.from(order);
        if (!order.getStatus().canTransitionTo(nextStatus)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                "Order status cannot move from " + order.getStatus() + " to " + nextStatus);
        }
        order.changeStatus(nextStatus);
        return OrderResponse.from(order);
    }

    private UserAccount findCustomer(String email) {
        return users.findByEmailIgnoreCase(email.trim().toLowerCase(Locale.ROOT))
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Customer account not found"));
    }
}
