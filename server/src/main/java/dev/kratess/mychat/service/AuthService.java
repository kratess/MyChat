package dev.kratess.mychat.service;

import dev.kratess.mychat.entity.User;
import dev.kratess.mychat.util.exception.CredentialsNotValidException;
import dev.kratess.mychat.util.exception.UserNotFoundException;
import dev.kratess.mychat.util.exception.UsernameAlreadyExistsException;
import org.apache.commons.lang3.tuple.Pair;

public interface AuthService {
    Pair<User, String> register(String username, String password) throws UsernameAlreadyExistsException;

    Pair<User, String> login(String username, String password) throws UserNotFoundException, CredentialsNotValidException;

    void logout(String token);
}
