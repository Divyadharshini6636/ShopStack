package com.shopstack.vendor;

import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.ArgumentMatchers.anyString;

import java.math.BigDecimal;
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

@WebMvcTest(VendorController.class)
@Import(com.shopstack.SecurityConfig.class)
class VendorSecurityTest {
    @Autowired MockMvc mvc;
    @MockBean VendorService service;
    @MockBean JwtDecoder jwtDecoder;
    @MockBean UserDetailsService userDetailsService;

    @Test
    void sellerWorkspaceRequiresVendorRole() throws Exception {
        mvc.perform(get("/api/vendor/dashboard")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/vendor/dashboard").with(jwt().authorities(new SimpleGrantedAuthority("ROLE_CUSTOMER"))))
            .andExpect(status().isForbidden());
        mvc.perform(get("/api/vendor/dashboard").with(jwt().authorities(new SimpleGrantedAuthority("ROLE_ADMINISTRATOR"))))
            .andExpect(status().isForbidden());
        when(service.summary("seller@example.com")).thenReturn(new VendorDashboardSummary(0, 0, 0, 0, java.math.BigDecimal.ZERO));
        mvc.perform(get("/api/vendor/dashboard").with(jwt().jwt(token -> token.subject("seller@example.com"))
                .authorities(new SimpleGrantedAuthority("ROLE_VENDOR"))))
            .andExpect(status().isOk());
    }

    @Test
    void analyticsAndNotificationsRemainVendorOnly() throws Exception {
        mvc.perform(get("/api/vendor/analytics")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/vendor/notifications").with(jwt().authorities(new SimpleGrantedAuthority("ROLE_CUSTOMER"))))
            .andExpect(status().isForbidden());
        when(service.analytics(eq("seller@example.com"), eq("day"), isNull(), isNull()))
            .thenReturn(new VendorAnalytics(2, 1, 1, 1, new BigDecimal("42.00"), List.of(), List.of()));
        mvc.perform(get("/api/vendor/analytics").with(jwt().jwt(token -> token.subject("seller@example.com"))
                .authorities(new SimpleGrantedAuthority("ROLE_VENDOR"))))
            .andExpect(status().isOk()).andExpect(jsonPath("$.revenue").value(42.0));
        when(service.notifications(anyString())).thenReturn(List.of(new VendorNotification("stock-1", "LOW_STOCK", "Low stock alert", "One left", java.time.Instant.parse("2026-01-01T00:00:00Z"))));
        mvc.perform(get("/api/vendor/notifications").with(jwt().jwt(token -> token.subject("seller@example.com"))
                .authorities(new SimpleGrantedAuthority("ROLE_VENDOR"))))
            .andExpect(status().isOk()).andExpect(jsonPath("$[0].type").value("LOW_STOCK"));
    }
}
