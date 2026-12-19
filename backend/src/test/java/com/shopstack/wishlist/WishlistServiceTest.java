package com.shopstack.wishlist;

import static org.junit.jupiter.api.Assertions.assertEquals;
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
import org.springframework.test.util.ReflectionTestUtils;

class WishlistServiceTest {
    private WishlistItemRepository wishlist;
    private UserAccountRepository users;
    private ProductRepository products;
    private WishlistService service;
    private UserAccount customer;
    private Product product;

    @BeforeEach
    void setup() {
        wishlist = org.mockito.Mockito.mock(WishlistItemRepository.class);
        users = org.mockito.Mockito.mock(UserAccountRepository.class);
        products = org.mockito.Mockito.mock(ProductRepository.class);
        service = new WishlistService(wishlist, users, products);
        customer = new UserAccount("Shopper", "shopper@example.com", "hash", UserRole.CUSTOMER);
        ReflectionTestUtils.setField(customer, "id", 7L);
        product = new Product("Market Tote", "Accessories", "ShopStack", "Canvas bag", "/bag.jpg",
            new BigDecimal("29.95"), 4, "Vendor", "Details", false);
        ReflectionTestUtils.setField(product, "id", 51L);
        when(users.findByEmailIgnoreCase("shopper@example.com")).thenReturn(Optional.of(customer));
    }

    @Test
    void addingSameProductIsIdempotentAndScopedToAuthenticatedCustomer() {
        WishlistItem row = new WishlistItem(customer, product);
        when(products.findById(51L)).thenReturn(Optional.of(product));
        when(wishlist.findByCustomer_IdAndProduct_Id(7L, 51L)).thenReturn(Optional.of(row));

        WishlistAddResult result = service.add("SHOPPER@example.com", 51L);

        assertEquals(false, result.created());
        assertEquals(51L, result.item().productId());
        verify(wishlist).findByCustomer_IdAndProduct_Id(7L, 51L);
        org.mockito.Mockito.verify(wishlist, org.mockito.Mockito.never()).insertIfAbsent(7L, 51L);
    }

    @Test
    void addingNewProductInsertsAndReturnsThePersistedEntry() {
        WishlistItem row = new WishlistItem(customer, product);
        when(products.findById(51L)).thenReturn(Optional.of(product));
        when(wishlist.findByCustomer_IdAndProduct_Id(7L, 51L)).thenReturn(Optional.empty(), Optional.of(row));
        when(wishlist.insertIfAbsent(7L, 51L)).thenReturn(1);

        WishlistAddResult result = service.add("shopper@example.com", 51L);

        assertEquals(true, result.created());
        assertEquals(51L, result.item().productId());
        verify(wishlist).insertIfAbsent(7L, 51L);
    }

    @Test
    void concurrentDuplicateInsertUsesDatabaseConflictConstraint() {
        WishlistItem row = new WishlistItem(customer, product);
        when(products.findById(51L)).thenReturn(Optional.of(product));
        when(wishlist.findByCustomer_IdAndProduct_Id(7L, 51L)).thenReturn(Optional.empty(), Optional.of(row));
        when(wishlist.insertIfAbsent(7L, 51L)).thenReturn(0);

        WishlistAddResult result = service.add("shopper@example.com", 51L);

        assertEquals(false, result.created());
        verify(wishlist).insertIfAbsent(7L, 51L);
    }

    @Test
    void listingAndRemovingUseOnlyTheAuthenticatedCustomersId() {
        WishlistItem row = new WishlistItem(customer, product);
        when(wishlist.findAllForCustomer(7L)).thenReturn(List.of(row));
        assertEquals(1, service.list("shopper@example.com").size());
        service.remove("shopper@example.com", 51L);
        verify(wishlist).findAllForCustomer(7L);
        verify(wishlist).deleteForCustomerAndProduct(7L, 51L);
        verify(wishlist).existsByCustomer_IdAndProduct_Id(7L, 51L);
    }

    @Test
    void anotherCustomerLoadsAnIndependentWishlist() {
        UserAccount otherCustomer = new UserAccount("Other", "other@example.com", "hash", UserRole.CUSTOMER);
        ReflectionTestUtils.setField(otherCustomer, "id", 8L);
        when(users.findByEmailIgnoreCase("other@example.com")).thenReturn(Optional.of(otherCustomer));
        when(wishlist.findAllForCustomer(8L)).thenReturn(List.of());

        assertEquals(0, service.list("other@example.com").size());
        verify(wishlist).findAllForCustomer(8L);
    }
}
