package com.shopstack.auth;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.Instant;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(AuthController.class)
@Import(com.shopstack.SecurityConfig.class)
class AuthApiSecurityTest {
    @Autowired MockMvc mvc;
    @MockBean AuthService auth;
    @MockBean JwtDecoder jwtDecoder;
    @MockBean UserDetailsService userDetailsService;

    @Test
    void registrationAndLoginRoutesArePublic() throws Exception {
        AuthResponse response = new AuthResponse("token-value", "Bearer", Instant.now().plusSeconds(600),
            new UserView(1L, "Shopper", "shopper@example.com", UserRole.CUSTOMER, null, null));
        when(auth.register(any())).thenReturn(response);
        when(auth.login(any())).thenReturn(response);

        mvc.perform(post("/api/auth/register").contentType(MediaType.APPLICATION_JSON)
                .content("{\"fullName\":\"Shopper\",\"email\":\"shopper@example.com\",\"password\":\"long-enough-password\"}"))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.user.role").value("CUSTOMER"))
            .andExpect(jsonPath("$.user.passwordHash").doesNotExist());
        mvc.perform(post("/api/auth/login").contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"shopper@example.com\",\"password\":\"long-enough-password\"}"))
            .andExpect(status().isOk());
    }

    @Test
    void rolePathsRequireMatchingRoleAndUserProfileRequiresAuthentication() throws Exception {
        mvc.perform(get("/api/users/me")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/admin/audit").with(jwt().authorities(new SimpleGrantedAuthority("ROLE_CUSTOMER"))))
            .andExpect(status().isForbidden());
        mvc.perform(get("/api/admin/audit").with(jwt().authorities(new SimpleGrantedAuthority("ROLE_ADMINISTRATOR"))))
            .andExpect(status().isNotFound());
        mvc.perform(get("/api/vendor/report").with(jwt().authorities(new SimpleGrantedAuthority("ROLE_ADMINISTRATOR"))))
            .andExpect(status().isForbidden());
    }
}
