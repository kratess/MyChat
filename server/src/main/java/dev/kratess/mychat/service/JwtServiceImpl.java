package dev.kratess.mychat.service;

import io.jsonwebtoken.*;
import io.jsonwebtoken.io.Decoders;
import io.jsonwebtoken.security.Keys;
import io.jsonwebtoken.security.SignatureException;

import javax.naming.Context;
import javax.naming.InitialContext;
import javax.naming.NamingException;
import java.nio.charset.StandardCharsets;
import java.security.Key;
import java.util.Date;
import java.util.Map;
import java.util.function.Function;

public class JwtServiceImpl implements JwtService {
    private static JwtServiceImpl instance;
    private final String SECRET_KEY;
    private final long EXPIRY_DURATION_MS;

    // Private constructor to prevent direct instantiation
    private JwtServiceImpl() {
        this.SECRET_KEY = lookupSecretKey();
        this.EXPIRY_DURATION_MS = lookupExpiryDuration();
    }

    // Global access point
    public static synchronized JwtServiceImpl getInstance() {
        if (instance == null) {
            instance = new JwtServiceImpl();
        }

        return instance;
    }

    private String lookupSecretKey() {
        try {
            Context initCtx = new InitialContext();
            Context envCtx = (Context) initCtx.lookup("java:comp/env");
            return (String) envCtx.lookup("jwt/secretKey");
        } catch (NamingException e) {
            throw new RuntimeException("Failed to lookup JWT secret key from JNDI", e);
        }
    }

    private long lookupExpiryDuration() {
        try {
            Context initCtx = new InitialContext();
            Context envCtx = (Context) initCtx.lookup("java:comp/env");
            String expiryString = (String) envCtx.lookup("jwt/expiryMs");
            return Long.parseLong(expiryString);
        } catch (NamingException | NumberFormatException e) {
            // fallback to 1 day if not found or invalid
            return 86400000L; // 1 day
        }
    }

    @Override
    public String generateToken(String sub, Map<String, ?> claims) {
        return Jwts.builder()
                .subject(sub)
                .claims(claims)
                .issuedAt(new Date())
                .expiration(new Date(System.currentTimeMillis() + EXPIRY_DURATION_MS))
                .signWith(Keys.hmacShaKeyFor(SECRET_KEY.getBytes(StandardCharsets.UTF_8)))
                .compact();
    }

    @Override
    public String extractSubject(String token) {
        try {
            return extractClaim(token, Claims::getSubject);
        } catch (Exception ex) {
            return null;
        }
    }

    private <T> T extractClaim(String token, Function<Claims, T> claimsResolvers) throws SignatureException {
        final Claims claims = extractClaims(token);
        return claimsResolvers.apply(claims);
    }

    private Claims extractClaims(String token) throws SignatureException {
        return Jwts.parser()
                .verifyWith(Keys.hmacShaKeyFor(SECRET_KEY.getBytes(StandardCharsets.UTF_8)))
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }
}