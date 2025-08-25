package dev.kratess.mychat.service;

import java.util.Map;

public interface JwtService {
    String generateToken(String sub, Map<String, ?> claims);

    String extractSubject(String token);
}
