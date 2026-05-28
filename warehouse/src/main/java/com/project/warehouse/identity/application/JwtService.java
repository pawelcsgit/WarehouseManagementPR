package com.project.warehouse.identity.application;

import com.auth0.jwt.JWT;
import com.auth0.jwt.algorithms.Algorithm;
import com.auth0.jwt.interfaces.DecodedJWT;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.Collection;
import java.util.Date;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class JwtService {

    private final Algorithm algorithm;
    private final String issuer;
    private final long expirationSeconds;

    public JwtService(@Value("${warehouse.jwt.secret}") String secret,
                      @Value("${warehouse.jwt.issuer:warehouse-app}") String issuer,
                      @Value("${warehouse.jwt.expiration-seconds:86400}") long expirationSeconds) {
        this.algorithm = Algorithm.HMAC256(secret);
        this.issuer = issuer;
        this.expirationSeconds = expirationSeconds;
    }

    public String generateToken(UserDetails userDetails) {
        Instant now = Instant.now();
        Instant expiresAt = now.plusSeconds(expirationSeconds);
        Collection<? extends GrantedAuthority> authorities = userDetails.getAuthorities();

        return JWT.create()
                .withIssuer(issuer)
                .withSubject(userDetails.getUsername())
                .withIssuedAt(Date.from(now))
                .withExpiresAt(Date.from(expiresAt))
                .withClaim("roles", authorities.stream()
                        .map(GrantedAuthority::getAuthority)
                        .collect(Collectors.toList()))
                .sign(algorithm);
    }

    public String extractUsername(String token) {
        return decode(token).getSubject();
    }

    public Set<String> extractAuthorities(String token) {
        return decode(token).getClaim("roles").asList(String.class).stream()
                .collect(Collectors.toSet());
    }

    public boolean isTokenValid(String token, UserDetails userDetails) {
        DecodedJWT jwt = decode(token);
        return userDetails.getUsername().equals(jwt.getSubject())
                && jwt.getExpiresAtAsInstant().isAfter(Instant.now());
    }

    private DecodedJWT decode(String token) {
        return JWT.require(algorithm)
                .withIssuer(issuer)
                .build()
                .verify(token);
    }
}
