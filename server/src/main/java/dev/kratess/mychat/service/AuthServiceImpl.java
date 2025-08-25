package dev.kratess.mychat.service;

import dev.kratess.mychat.dao.JwtDao;
import dev.kratess.mychat.dao.JwtDaoJdbcImpl;
import dev.kratess.mychat.dao.UserDao;
import dev.kratess.mychat.dao.UserDaoJdbcImpl;
import dev.kratess.mychat.entity.Jwt;
import dev.kratess.mychat.entity.User;
import dev.kratess.mychat.util.exception.CredentialsNotValidException;
import dev.kratess.mychat.util.exception.UserNotFoundException;
import dev.kratess.mychat.util.exception.UsernameAlreadyExistsException;
import org.apache.commons.lang3.tuple.Pair;
import org.mindrot.jbcrypt.BCrypt;

import java.util.HashMap;
import java.util.Map;

public class AuthServiceImpl implements AuthService {
    private final UserDao userDao;
    private final JwtDao jwtDao;

    public AuthServiceImpl() {
        // Initialize dao
        userDao = new UserDaoJdbcImpl();
        jwtDao = new JwtDaoJdbcImpl();
    }

    @Override
    public Pair<User, String> register(String username, String password) throws UsernameAlreadyExistsException {
        if (userDao.findByUsername(username).isPresent()) throw new UsernameAlreadyExistsException();

        String hashedPassword = BCrypt.hashpw(password, BCrypt.gensalt());
        User user = User.builder().username(username).password(hashedPassword).build();
        userDao.save(user); // id is set from method save
        final String token = generateJwt(user);
        return Pair.of(user, token);
    }

    @Override
    public Pair<User, String> login(String username, String password) throws UserNotFoundException, CredentialsNotValidException {
        User user = userDao.findByUsername(username).orElseThrow(UserNotFoundException::new);

        if (BCrypt.checkpw(password, user.getPassword())) {
            final String token = generateJwt(user);

            return Pair.of(user, token);
        } else {
            throw new CredentialsNotValidException();
        }
    }

    @Override
    public void logout(String token) {
        jwtDao.delete(token);
    }

    private String generateJwt(User user) {
        JwtService jwtService = JwtServiceImpl.getInstance();
        Map<String, Object> claims = new HashMap<>();
        claims.put("username", user.getUsername());
        final String token = jwtService.generateToken(String.valueOf(user.getId()), claims);

        Jwt jwt = new Jwt(token, user.getId());
        jwtDao.save(jwt);

        return token;
    }
}
