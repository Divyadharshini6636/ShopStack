package com.shopstack.auth;

import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.shopstack.SecurityConfig;
import com.shopstack.admin.AdminController;
import com.shopstack.admin.AdminService;
import com.shopstack.admin.MarketplaceOverview;
import java.math.BigDecimal;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(AdminController.class)
@Import(SecurityConfig.class)
class AdminSecurityTest {
    @Autowired MockMvc mvc;
    @MockBean AdminService service;
    @MockBean JwtDecoder jwtDecoder;
    @MockBean UserDetailsService userDetailsService;

    @Test
    void administratorApisRejectCustomersAndVendors() throws Exception {
        mvc.perform(get("/api/admin/overview")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/admin/overview").with(jwt().authorities(new SimpleGrantedAuthority("ROLE_CUSTOMER"))))
            .andExpect(status().isForbidden());
        mvc.perform(get("/api/admin/overview").with(jwt().authorities(new SimpleGrantedAuthority("ROLE_VENDOR"))))
            .andExpect(status().isForbidden());
        when(service.overview()).thenReturn(new MarketplaceOverview(0,0,0,0,0, BigDecimal.ZERO));
        mvc.perform(get("/api/admin/overview").with(jwt().authorities(new SimpleGrantedAuthority("ROLE_ADMINISTRATOR"))))
            .andExpect(status().isOk());
    }
}
