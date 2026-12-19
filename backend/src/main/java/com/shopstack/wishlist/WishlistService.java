package com.shopstack.wishlist;

import com.shopstack.auth.UserAccount;
import com.shopstack.auth.UserAccountRepository;
import com.shopstack.auth.UserRole;
import com.shopstack.product.Product;
import com.shopstack.product.ProductRepository;
import java.util.List;
import java.util.Locale;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class WishlistService {
    private final WishlistItemRepository wishlist;
    private final UserAccountRepository users;
    private final ProductRepository products;

    public WishlistService(WishlistItemRepository wishlist, UserAccountRepository users, ProductRepository products) {
        this.wishlist = wishlist;
        this.users = users;
        this.products = products;
    }

    @Transactional
    public WishlistAddResult add(String authenticatedEmail, Long productId) {
        UserAccount customer = findCustomer(authenticatedEmail);
        Product product = products.findById(productId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Product not found"));
        var existing = wishlist.findByCustomer_IdAndProduct_Id(customer.getId(), productId);
        if (existing.isPresent()) return new WishlistAddResult(WishlistItemView.from(existing.get()), false);
        boolean created = wishlist.insertIfAbsent(customer.getId(), productId) == 1;
        WishlistItem item = wishlist.findByCustomer_IdAndProduct_Id(customer.getId(), productId)
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.CONFLICT, "Wishlist entry could not be created"));
        return new WishlistAddResult(WishlistItemView.from(item), created);
    }

    @Transactional(readOnly = true)
    public List<WishlistItemView> list(String authenticatedEmail) {
        UserAccount customer = findCustomer(authenticatedEmail);
        return wishlist.findAllForCustomer(customer.getId()).stream().map(WishlistItemView::from).toList();
    }

    @Transactional
    public void remove(String authenticatedEmail, Long productId) {
        UserAccount customer = findCustomer(authenticatedEmail);
        wishlist.deleteForCustomerAndProduct(customer.getId(), productId);
        if (wishlist.existsByCustomer_IdAndProduct_Id(customer.getId(), productId)) {
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, "Wishlist item could not be removed");
        }
    }

    @Transactional(readOnly = true)
    public WishlistCheckResponse check(String authenticatedEmail, Long productId) {
        UserAccount customer = findCustomer(authenticatedEmail);
        return new WishlistCheckResponse(productId, wishlist.existsByCustomer_IdAndProduct_Id(customer.getId(), productId));
    }

    private UserAccount findCustomer(String authenticatedEmail) {
        UserAccount account = users.findByEmailIgnoreCase(authenticatedEmail.trim().toLowerCase(Locale.ROOT))
            .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Customer account not found"));
        if (account.getRole() != UserRole.CUSTOMER) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Wishlist access is limited to customers");
        }
        return account;
    }
}
