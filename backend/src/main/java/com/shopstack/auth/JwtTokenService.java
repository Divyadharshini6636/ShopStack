package com.shopstack.auth;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.security.oauth2.jwt.JwsHeader;
import org.springframework.stereotype.Service;

@Service
public class JwtTokenService {
    private final JwtEncoder encoder;
    private final String issuer;
    private final Duration lifetime;

    public JwtTokenService(JwtEncoder encoder,
            @Value("${shopstack.jwt.issuer}") String issuer,
            @Value("${shopstack.jwt.expiration-minutes:60}") long expirationMinutes) {
        if (expirationMinutes < 1 || expirationMinutes > 1440) {
            throw new IllegalArgumentException("JWT expiration must be between 1 and 1440 minutes");
        }
        this.encoder = encoder;
        this.issuer = issuer;
        this.lifetime = Duration.ofMinutes(expirationMinutes);
    }

    public IssuedToken issue(UserAccount account) {
        return issue(account, account.getRole() != UserRole.VENDOR);
    }

    public IssuedToken issue(UserAccount account, boolean vendorApproved) {
        Instant issuedAt = Instant.now();
        Instant expiresAt = issuedAt.plus(lifetime);
        JwtClaimsSet claims = JwtClaimsSet.builder()
            .issuer(issuer)
            .subject(account.getEmail())
            .issuedAt(issuedAt)
            .expiresAt(expiresAt)
            .id(UUID.randomUUID().toString())
            .claim("roles", account.getRole() == UserRole.VENDOR && !vendorApproved
                ? List.of() : List.of(account.getRole().name()))
            .build();
        JwsHeader header = JwsHeader.with(MacAlgorithm.HS256).build();
        String value = encoder.encode(JwtEncoderParameters.from(header, claims)).getTokenValue();
        return new IssuedToken(value, expiresAt);
    }

    public record IssuedToken(String value, Instant expiresAt) {}
}
