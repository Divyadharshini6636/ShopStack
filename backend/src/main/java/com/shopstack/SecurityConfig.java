
package com.shopstack;

import java.util.List;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.oauth2.server.resource.authentication.JwtGrantedAuthoritiesConverter;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

@Configuration
public class SecurityConfig {

    @Bean
    CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration configuration = new CorsConfiguration();

       configuration.setAllowedOrigins(
    List.of(
        "http://localhost:5173",
        "https://shopstack-orcin.vercel.app"
    )
);

        configuration.setAllowedMethods(
            List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS")
        );

        configuration.setAllowedHeaders(List.of("*"));

        UrlBasedCorsConfigurationSource source =
            new UrlBasedCorsConfigurationSource();

        source.registerCorsConfiguration("/**", configuration);

        return source;
    }

    @Bean
    JwtAuthenticationConverter jwtAuthenticationConverter() {
        JwtGrantedAuthoritiesConverter roles = new JwtGrantedAuthoritiesConverter();
        roles.setAuthoritiesClaimName("roles");
        roles.setAuthorityPrefix("ROLE_");
        JwtAuthenticationConverter converter = new JwtAuthenticationConverter();
        converter.setJwtGrantedAuthoritiesConverter(roles);
        return converter;
    }

    @Bean
    SecurityFilterChain securityFilterChain(HttpSecurity http, JwtAuthenticationConverter jwtAuthenticationConverter)
            throws Exception {

        return http
            .cors(Customizer.withDefaults())
            .csrf(csrf -> csrf.disable())
            .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))

            .authorizeHttpRequests(auth -> auth

                .requestMatchers(HttpMethod.POST, "/api/auth/register", "/api/auth/register/vendor", "/api/auth/login").permitAll()

                // Product management is limited to marketplace operators.
                .requestMatchers(HttpMethod.POST, "/api/products", "/api/products/**").hasRole("ADMINISTRATOR")
                .requestMatchers(HttpMethod.PUT, "/api/products", "/api/products/**").hasRole("ADMINISTRATOR")
                .requestMatchers(HttpMethod.PATCH, "/api/products", "/api/products/**").hasRole("ADMINISTRATOR")
                .requestMatchers(HttpMethod.DELETE, "/api/products", "/api/products/**").hasRole("ADMINISTRATOR")

                // Administrator order operations are explicitly separated from customer routes.
                .requestMatchers("/api/orders/admin", "/api/orders/admin/**").hasRole("ADMINISTRATOR")

                // Customers can only use their own order endpoints.
                .requestMatchers("/api/orders", "/api/orders/**").hasRole("CUSTOMER")

                // Wishlists are private to their authenticated customer owner.
                .requestMatchers("/api/wishlist", "/api/wishlist/**").hasRole("CUSTOMER")

                // Public product browsing
                .requestMatchers(
                    HttpMethod.GET,
                    "/api/products",
                    "/api/products/**",
                    "/api/categories",
                    "/api/categories/**"
                ).permitAll()

                // Health check
                .requestMatchers("/api/health").permitAll()
                // Uploaded catalog images are public assets; upload itself remains vendor-authenticated.
                .requestMatchers(HttpMethod.GET, "/uploads/products/**").permitAll()

                .requestMatchers("/api/admin/**").hasRole("ADMINISTRATOR")
                .requestMatchers("/api/vendor/**").hasRole("VENDOR")
                .requestMatchers("/api/warehouse/**").hasRole("WAREHOUSE_STAFF")

                // All other APIs require authentication
                .anyRequest().authenticated()
            )
            .oauth2ResourceServer(oauth2 -> oauth2.jwt(jwt -> jwt.jwtAuthenticationConverter(jwtAuthenticationConverter)))
            .httpBasic(Customizer.withDefaults())
            .build();
    }
}
