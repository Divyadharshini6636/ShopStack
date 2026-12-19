package com.shopstack.auth;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.nimbusds.jose.jwk.source.ImmutableSecret;
import java.security.SecureRandom;
import javax.crypto.SecretKey;
import javax.crypto.spec.SecretKeySpec;
import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.JwtException;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.oauth2.jwt.NimbusJwtEncoder;

class JwtTokenServiceTest {
    @Test
    void issuedJwtHasRoleAndIsValidatedBySignatureAndIssuer() {
        byte[] keyBytes = new byte[48];
        new SecureRandom().nextBytes(keyBytes);
        SecretKey key = new SecretKeySpec(keyBytes, "HmacSHA256");
        JwtEncoder encoder = new NimbusJwtEncoder(new ImmutableSecret<>(key));
        NimbusJwtDecoder concreteDecoder = NimbusJwtDecoder.withSecretKey(key).macAlgorithm(MacAlgorithm.HS256).build();
        concreteDecoder.setJwtValidator(JwtValidators.createDefaultWithIssuer("shopstack-test"));
        JwtDecoder decoder = concreteDecoder;
        JwtTokenService service = new JwtTokenService(encoder, "shopstack-test", 5);

        String value = service.issue(new UserAccount("Shopper", "shopper@example.com", "hash", UserRole.CUSTOMER)).value();
        Jwt decoded = decoder.decode(value);

        assertEquals("shopper@example.com", decoded.getSubject());
        assertEquals("shopstack-test", decoded.getClaimAsString("iss"));
        assertEquals("CUSTOMER", ((java.util.List<?>) decoded.getClaim("roles")).getFirst());

        JwtDecoder wrongKeyDecoder = NimbusJwtDecoder.withSecretKey(
            new SecretKeySpec(new byte[48], "HmacSHA256")).macAlgorithm(MacAlgorithm.HS256).build();
        assertThrows(JwtException.class, () -> wrongKeyDecoder.decode(value));
    }

    @Test
    void pendingVendorTokenHasNoSellerAuthorityClaim() {
        byte[] keyBytes = new byte[48]; new SecureRandom().nextBytes(keyBytes);
        SecretKey key = new SecretKeySpec(keyBytes, "HmacSHA256");
        JwtEncoder encoder = new NimbusJwtEncoder(new ImmutableSecret<>(key));
        JwtTokenService service = new JwtTokenService(encoder, "shopstack-test", 5);
        String value = service.issue(new UserAccount("Seller", "seller@example.com", "hash", UserRole.VENDOR), false).value();
        Jwt decoded = NimbusJwtDecoder.withSecretKey(key).macAlgorithm(MacAlgorithm.HS256).build().decode(value);
        assertEquals(java.util.List.of(), decoded.getClaim("roles"));
    }

    @Test
    void disabledOrDeletedAccountsCannotContinueUsingOldTokens() {
        byte[] keyBytes = new byte[48]; new SecureRandom().nextBytes(keyBytes);
        SecretKey key = new SecretKeySpec(keyBytes, "HmacSHA256");
        JwtEncoder encoder = new NimbusJwtEncoder(new ImmutableSecret<>(key));
        JwtTokenService service = new JwtTokenService(encoder, "shopstack-test", 5);
        String value = service.issue(new UserAccount("Shopper", "shopper@example.com", "hash", UserRole.CUSTOMER)).value();
        UserAccountRepository users = org.mockito.Mockito.mock(UserAccountRepository.class);
        org.mockito.Mockito.when(users.findByEmailIgnoreCase("shopper@example.com")).thenReturn(java.util.Optional.empty());
        JwtDecoder decoder = new JwtConfiguration().jwtDecoder(key, "shopstack-test", users);
        assertThrows(JwtException.class, () -> decoder.decode(value));
    }
}
