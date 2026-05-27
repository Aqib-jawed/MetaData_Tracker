package com.metatracker.security;

import com.metatracker.entity.AppUser;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Date;
import javax.crypto.SecretKey;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service
public class JwtService {

    private final String secret;
    private final long expirationMs;

    /**
     * Creates a JWT service.
     *
     * @param secret JWT signing secret
     * @param expirationMs token expiration in milliseconds
     */
    public JwtService(
            @Value("${jwt.secret}") String secret,
            @Value("${jwt.expiration-ms}") long expirationMs
    ) {
        this.secret = secret;
        this.expirationMs = expirationMs;
    }

    /**
     * Generates a JWT for an application user.
     *
     * @param user application user
     * @return signed JWT
     */
    public String generateToken(AppUser user) {
        Instant now = Instant.now();
        return Jwts.builder()
                .subject(user.getUsername())
                .claim("role", user.getRole().name())
                .issuedAt(Date.from(now))
                .expiration(Date.from(now.plusMillis(expirationMs)))
                .signWith(signingKey())
                .compact();
    }

    /**
     * Extracts the username from a JWT subject.
     *
     * @param token JWT
     * @return username
     */
    public String extractUsername(String token) {
        return claims(token).getSubject();
    }

    /**
     * Checks whether a token belongs to a username and has not expired.
     *
     * @param token JWT
     * @param username expected username
     * @return true when valid
     */
    public boolean isTokenValid(String token, String username) {
        Claims claims = claims(token);
        return username.equals(claims.getSubject()) && claims.getExpiration().after(new Date());
    }

    /**
     * Returns configured token expiration duration.
     *
     * @return expiration in milliseconds
     */
    public long expirationMs() {
        return expirationMs;
    }

    private Claims claims(String token) {
        return Jwts.parser()
                .verifyWith(signingKey())
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }

    private SecretKey signingKey() {
        return Keys.hmacShaKeyFor(secret.getBytes(StandardCharsets.UTF_8));
    }
}
