package com.shopstack.wishlist;

import jakarta.validation.constraints.Positive;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.validation.annotation.Validated;

@RestController
@Validated
@RequestMapping("/api/wishlist")
public class WishlistController {
    private final WishlistService wishlist;

    public WishlistController(WishlistService wishlist) { this.wishlist = wishlist; }

    @PostMapping("/{productId}")
    public ResponseEntity<WishlistItemView> add(Authentication authentication, @PathVariable @Positive Long productId) {
        WishlistAddResult result = wishlist.add(authentication.getName(), productId);
        return ResponseEntity.status(result.created() ? HttpStatus.CREATED : HttpStatus.OK).body(result.item());
    }

    @GetMapping
    public List<WishlistItemView> list(Authentication authentication) { return wishlist.list(authentication.getName()); }

    @DeleteMapping("/{productId}")
    public ResponseEntity<Void> remove(Authentication authentication, @PathVariable @Positive Long productId) {
        wishlist.remove(authentication.getName(), productId);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/check/{productId}")
    public WishlistCheckResponse check(Authentication authentication, @PathVariable @Positive Long productId) {
        return wishlist.check(authentication.getName(), productId);
    }
}
