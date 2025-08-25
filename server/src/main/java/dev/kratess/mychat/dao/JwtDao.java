package dev.kratess.mychat.dao;

import dev.kratess.mychat.entity.Jwt;

import java.util.Optional;

public interface JwtDao {
    void save(Jwt jwt);

    Optional<Jwt> findByToken(String token);

    void delete(String token);
}