package dev.kratess.mychat.dao;

import dev.kratess.mychat.entity.User;

import java.util.Optional;

public interface UserDao {

    boolean save(User user);

    Optional<User> findById(int id);

    Optional<User> findByUsername(String username);

    boolean updateUsername(User user);

    boolean updatePropic(User user);
}