package com.shopstack.wishlist;

import static org.mockito.Mockito.when;
import static org.mockito.ArgumentMatchers.eq;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.shopstack.SecurityConfig;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(WishlistController.class)
@Import(SecurityConfig.class)
class WishlistSecurityTest {
    @Autowired MockMvc mvc;
    @MockBean WishlistService wishlist;
    @MockBean JwtDecoder jwtDecoder;
    @MockBean UserDetailsService userDetailsService;

    @Test
    void wishlistIsRestrictedToCustomerRole() throws Exception {
        mvc.perform(get("/api/wishlist")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/wishlist").with(jwt().authorities(new SimpleGrantedAuthority("ROLE_VENDOR"))))
            .andExpect(status().isForbidden());
        mvc.perform(get("/api/wishlist").with(jwt().authorities(new SimpleGrantedAuthority("ROLE_ADMINISTRATOR"))))
            .andExpect(status().isForbidden());
        when(wishlist.list("shopper@example.com")).thenReturn(List.of());
        mvc.perform(get("/api/wishlist").with(jwt().jwt(token -> token.subject("shopper@example.com"))
                .authorities(new SimpleGrantedAuthority("ROLE_CUSTOMER"))))
            .andExpect(status().isOk());
    }

    @Test
    void customerCanAddListCheckAndRemoveWishlistItems() throws Exception {
        WishlistItemView item = new WishlistItemView(1L, 51L, "Market Tote", "Accessories", "ShopStack",
            "/bag.jpg", new java.math.BigDecimal("29.95"), 4, java.time.Instant.now());
        when(wishlist.add(eq("shopper@example.com"), eq(51L))).thenReturn(new WishlistAddResult(item, true));
        when(wishlist.check("shopper@example.com", 51L)).thenReturn(new WishlistCheckResponse(51L, true));
        var shopper = jwt().jwt(token -> token.subject("shopper@example.com"))
            .authorities(new SimpleGrantedAuthority("ROLE_CUSTOMER"));

        mvc.perform(post("/api/wishlist/51").with(shopper)).andExpect(status().isCreated());
        when(wishlist.add(eq("shopper@example.com"), eq(51L))).thenReturn(new WishlistAddResult(item, false));
        mvc.perform(post("/api/wishlist/51").with(shopper)).andExpect(status().isOk());
        mvc.perform(get("/api/wishlist/check/51").with(shopper)).andExpect(status().isOk())
            .andExpect(org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath("$.wishlisted").value(true));
        mvc.perform(delete("/api/wishlist/51").with(shopper)).andExpect(status().isNoContent());
    }
}
