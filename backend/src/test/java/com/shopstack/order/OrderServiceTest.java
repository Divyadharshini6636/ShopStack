package com.shopstack.order;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyCollection;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.shopstack.auth.UserAccount;
import com.shopstack.auth.UserAccountRepository;
import com.shopstack.auth.UserRole;
import com.shopstack.product.Product;
import com.shopstack.product.ProductRepository;
import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.server.ResponseStatusException;

class OrderServiceTest {
    private ProductRepository products;
    private UserAccountRepository users;
    private OrderRepository orders;
    private OrderService service;
    private UserAccount customer;
    private Product product;

    @BeforeEach
    void setup() {
        products = org.mockito.Mockito.mock(ProductRepository.class);
        users = org.mockito.Mockito.mock(UserAccountRepository.class);
        orders = org.mockito.Mockito.mock(OrderRepository.class);
        service = new OrderService(products, users, orders);
        customer = new UserAccount("Buyer", "buyer@example.com", "hash", UserRole.CUSTOMER);
        ReflectionTestUtils.setField(customer, "id", 7L);
        product = new Product("Mug", "Home", "Field", "A mug", "/mug.jpg",
            new BigDecimal("10.00"), 5, "Seller", "Seller details", false);
        ReflectionTestUtils.setField(product, "id", 11L);
        when(users.findByEmailIgnoreCase("buyer@example.com")).thenReturn(Optional.of(customer));
        when(products.findAllByIdsForUpdate(anyCollection())).thenReturn(List.of(product));
        when(orders.save(any(CustomerOrder.class))).thenAnswer(invocation -> invocation.getArgument(0));
    }

    @Test
    void createsCashOnDeliveryOrderUsingDatabasePricesAndReservesStock() {
        OrderResponse result = service.create("BUYER@example.com", request(2));

        assertEquals("PLACED", result.status());
        assertEquals("CASH_ON_DELIVERY", result.paymentMethod());
        assertEquals(new BigDecimal("20.00"), result.subtotal());
        assertEquals(new BigDecimal("5.00"), result.deliveryCharge());
        assertEquals(new BigDecimal("25.00"), result.total());
        assertEquals(new BigDecimal("10.00"), result.items().getFirst().unitPrice());
        assertEquals(3, product.getStockQuantity());
        verify(orders).save(any(CustomerOrder.class));
    }

    @Test
    void rejectsUnavailableStockWithoutCreatingAnOrderOrChangingStock() {
        ResponseStatusException error = assertThrows(ResponseStatusException.class,
            () -> service.create("buyer@example.com", request(6)));

        assertEquals(HttpStatus.CONFLICT, error.getStatusCode());
        assertEquals(5, product.getStockQuantity());
        verify(orders, never()).save(any(CustomerOrder.class));
    }

    @Test
    void orderReadIsScopedToTheAuthenticatedCustomer() {
        when(orders.findByIdAndCustomer_Id(55L, 7L)).thenReturn(Optional.empty());

        ResponseStatusException error = assertThrows(ResponseStatusException.class,
            () -> service.get("buyer@example.com", 55L));

        assertEquals(HttpStatus.NOT_FOUND, error.getStatusCode());
        verify(orders).findByIdAndCustomer_Id(55L, 7L);
    }

    @Test
    void administratorStatusChangeAllowsOnlyTheNextValidStep() {
        CustomerOrder order = new CustomerOrder(customer, request(1), new BigDecimal("10.00"),
            new BigDecimal("5.00"), new BigDecimal("15.00"));
        when(orders.findByIdForUpdate(55L)).thenReturn(Optional.of(order));

        OrderResponse response = service.updateStatus(55L, OrderStatus.CONFIRMED);

        assertEquals("CONFIRMED", response.status());
        assertEquals(OrderStatus.CONFIRMED, order.getStatus());
    }

    @Test
    void administratorCannotSkipOrReverseOrderStatus() {
        CustomerOrder order = new CustomerOrder(customer, request(1), new BigDecimal("10.00"),
            new BigDecimal("5.00"), new BigDecimal("15.00"));
        when(orders.findByIdForUpdate(55L)).thenReturn(Optional.of(order));

        ResponseStatusException error = assertThrows(ResponseStatusException.class,
            () -> service.updateStatus(55L, OrderStatus.SHIPPED));

        assertEquals(HttpStatus.CONFLICT, error.getStatusCode());
        assertEquals(OrderStatus.PLACED, order.getStatus());
    }

    private CreateOrderRequest request(int quantity) {
        return new CreateOrderRequest("Buyer", "+1 555 010 1234", "buyer@example.com",
            "1 Main Street", "Town", "State", "12345",
            List.of(new CreateOrderRequest.OrderLineRequest(11L, quantity)));
    }
}
