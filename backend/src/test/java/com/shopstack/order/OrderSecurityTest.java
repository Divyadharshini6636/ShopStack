package com.shopstack.order;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(OrderController.class)
@Import(com.shopstack.SecurityConfig.class)
class OrderSecurityTest {
    @Autowired MockMvc mvc;
    @MockBean OrderService orderService;
    @MockBean JwtDecoder jwtDecoder;
    @MockBean UserDetailsService userDetailsService;

    @Test
    void orderRoutesRequireCustomerAuthentication() throws Exception {
        mvc.perform(get("/api/orders")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/orders").with(jwt().authorities(new SimpleGrantedAuthority("ROLE_VENDOR"))))
            .andExpect(status().isForbidden());
        mvc.perform(get("/api/orders").with(jwt().authorities(new SimpleGrantedAuthority("ROLE_ADMINISTRATOR"))))
            .andExpect(status().isForbidden());
        mvc.perform(get("/api/orders").with(jwt().authorities(new SimpleGrantedAuthority("ROLE_WAREHOUSE_STAFF"))))
            .andExpect(status().isForbidden());
        mvc.perform(get("/api/orders/admin").with(jwt().authorities(new SimpleGrantedAuthority("ROLE_CUSTOMER"))))
            .andExpect(status().isForbidden());
        mvc.perform(patch("/api/orders/admin/5/status").with(jwt().authorities(new SimpleGrantedAuthority("ROLE_CUSTOMER")))
                .contentType(MediaType.APPLICATION_JSON).content("{\"status\":\"CONFIRMED\"}"))
            .andExpect(status().isForbidden());
    }

    @Test
    void customerCanCreateOrderAndFetchOnlyThroughCustomerScopedService() throws Exception {
        OrderResponse response = new OrderResponse(5L, "PLACED", "CASH_ON_DELIVERY", "Buyer",
            "+1 555 010 1234", "buyer@example.com", "1 Main Street", "Town", "State", "12345",
            new BigDecimal("20.00"), new BigDecimal("5.00"), new BigDecimal("25.00"),
            Instant.now(), List.of());
        when(orderService.create(anyString(), any())).thenReturn(response);
        when(orderService.get(anyString(), any())).thenReturn(response);

        mvc.perform(post("/api/orders").with(jwt().authorities(new SimpleGrantedAuthority("ROLE_CUSTOMER")))
                .contentType(MediaType.APPLICATION_JSON)
                .content("""
                    {"fullName":"Buyer","phone":"+1 555 010 1234","email":"buyer@example.com",
                     "address":"1 Main Street","city":"Town","state":"State","pincode":"12345",
                     "items":[{"productId":11,"quantity":2}]}
                    """))
            .andExpect(status().isCreated());
        mvc.perform(get("/api/orders/5").with(jwt().authorities(new SimpleGrantedAuthority("ROLE_CUSTOMER"))))
            .andExpect(status().isOk());
    }

    @Test
    void administratorCanListAndUpdateOrderStatus() throws Exception {
        when(orderService.listAll()).thenReturn(List.of());

        mvc.perform(get("/api/orders/admin").with(jwt().authorities(new SimpleGrantedAuthority("ROLE_ADMINISTRATOR"))))
            .andExpect(status().isOk());
        mvc.perform(patch("/api/orders/admin/5/status")
                .with(jwt().authorities(new SimpleGrantedAuthority("ROLE_ADMINISTRATOR")))
                .contentType(MediaType.APPLICATION_JSON).content("{\"status\":\"CONFIRMED\"}"))
            .andExpect(status().isOk());
    }
}
