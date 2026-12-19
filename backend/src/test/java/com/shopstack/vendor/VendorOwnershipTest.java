package com.shopstack.vendor;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.shopstack.auth.*;
import com.shopstack.order.OrderItemRepository;
import com.shopstack.product.ProductRepository;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.web.server.ResponseStatusException;

class VendorOwnershipTest {
    @Test
    void sellerCannotUpdateProductOwnedByAnotherSeller() {
        UserAccount seller = new UserAccount("Seller", "seller@example.com", "hash", UserRole.VENDOR);
        ReflectionTestUtils.setField(seller, "id", 12L);
        VendorProfile profile = new VendorProfile(seller, "Green Market", "Retail", "123456789", "12 Market Road");
        ReflectionTestUtils.setField(profile, "id", 42L);
        profile.review(VendorApplicationStatus.APPROVED, 1L, null);
        UserAccountRepository users = org.mockito.Mockito.mock(UserAccountRepository.class);
        VendorProfileRepository vendors = org.mockito.Mockito.mock(VendorProfileRepository.class);
        ProductRepository products = org.mockito.Mockito.mock(ProductRepository.class);
        OrderItemRepository items = org.mockito.Mockito.mock(OrderItemRepository.class);
        when(users.findByEmailIgnoreCase("seller@example.com")).thenReturn(Optional.of(seller));
        when(vendors.findByUser_Id(12L)).thenReturn(Optional.of(profile));
        when(products.findByIdAndVendorProfileId(99L, 42L)).thenReturn(Optional.empty());
        VendorService service = new VendorService(vendors, users, products, items);

        ResponseStatusException error = assertThrows(ResponseStatusException.class, () -> service.updateProduct(
            "seller@example.com", 99L, new com.shopstack.product.ProductRequest("Name", "Home", "Brand", "Description", "/image",
                new java.math.BigDecimal("10.00"), 2, "Other", "Other address")));

        assertEquals(HttpStatus.NOT_FOUND, error.getStatusCode());
        verify(products).findByIdAndVendorProfileId(99L, 42L);
        verify(products, never()).findById(99L);
    }
}
