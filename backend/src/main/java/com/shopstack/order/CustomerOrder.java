package com.shopstack.order;

import com.shopstack.auth.UserAccount;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "customer_orders")
public class CustomerOrder {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "customer_id", nullable = false)
    private UserAccount customer;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 24)
    private OrderStatus status;
    @Column(name = "payment_method", nullable = false, length = 32)
    private String paymentMethod;
    @Column(name = "delivery_full_name", nullable = false, length = 120)
    private String fullName;
    @Column(name = "delivery_phone", nullable = false, length = 24)
    private String phone;
    @Column(name = "delivery_email", nullable = false, length = 254)
    private String email;
    @Column(name = "delivery_address", nullable = false, length = 300)
    private String address;
    @Column(name = "delivery_city", nullable = false, length = 100)
    private String city;
    @Column(name = "delivery_state", nullable = false, length = 100)
    private String state;
    @Column(name = "delivery_pincode", nullable = false, length = 20)
    private String pincode;
    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal subtotal;
    @Column(name = "delivery_charge", nullable = false, precision = 12, scale = 2)
    private BigDecimal deliveryCharge;
    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal total;
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @OneToMany(mappedBy = "order", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<OrderItem> items = new ArrayList<>();

    protected CustomerOrder() {}

    public CustomerOrder(UserAccount customer, CreateOrderRequest request, BigDecimal subtotal,
                         BigDecimal deliveryCharge, BigDecimal total) {
        this.customer = customer;
        this.status = OrderStatus.PLACED;
        this.paymentMethod = "CASH_ON_DELIVERY";
        this.fullName = request.fullName().trim();
        this.phone = request.phone().trim();
        this.email = request.email().trim();
        this.address = request.address().trim();
        this.city = request.city().trim();
        this.state = request.state().trim();
        this.pincode = request.pincode().trim();
        this.subtotal = subtotal;
        this.deliveryCharge = deliveryCharge;
        this.total = total;
        this.createdAt = Instant.now();
    }

    public void addItem(OrderItem item) {
        items.add(item);
        item.setOrder(this);
    }

    public Long getId() { return id; }
    public UserAccount getCustomer() { return customer; }
    public OrderStatus getStatus() { return status; }
    public String getPaymentMethod() { return paymentMethod; }
    public String getFullName() { return fullName; }
    public String getPhone() { return phone; }
    public String getEmail() { return email; }
    public String getAddress() { return address; }
    public String getCity() { return city; }
    public String getState() { return state; }
    public String getPincode() { return pincode; }
    public BigDecimal getSubtotal() { return subtotal; }
    public BigDecimal getDeliveryCharge() { return deliveryCharge; }
    public BigDecimal getTotal() { return total; }
    public Instant getCreatedAt() { return createdAt; }
    public List<OrderItem> getItems() { return items; }

    public void changeStatus(OrderStatus nextStatus) {
        this.status = nextStatus;
    }
}
