package dev.kratess.mychat.servlet;

import dev.kratess.mychat.dto.request.AuthRequestDto;
import dev.kratess.mychat.dto.response.AuthResponseDto;
import dev.kratess.mychat.dto.response.JwtResponseDto;
import dev.kratess.mychat.dto.response.UserResponseDto;
import dev.kratess.mychat.entity.User;
import dev.kratess.mychat.service.AuthService;
import dev.kratess.mychat.service.AuthServiceImpl;
import dev.kratess.mychat.util.ResponseUtil;
import dev.kratess.mychat.util.ValidationUtil;
import dev.kratess.mychat.util.exception.CredentialsNotValidException;
import dev.kratess.mychat.util.exception.UserNotFoundException;
import dev.kratess.mychat.util.exception.UsernameAlreadyExistsException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.apache.commons.lang3.tuple.Pair;

import javax.naming.Context;
import javax.naming.InitialContext;
import javax.naming.NamingException;
import java.io.IOException;

@WebServlet("/auth/*")
public class AuthServlet extends HttpServlet {
    private long EXPIRY_DURATION_MS = 86400000L; // default 1 day

    private AuthService authService;

    @Override
    public void init() {
        EXPIRY_DURATION_MS = lookupExpiryDuration();

        // Initialize service
        authService = new AuthServiceImpl();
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
    protected void doGet(HttpServletRequest req, HttpServletResponse res) throws IOException {
        String path = req.getPathInfo();
        if (path == null) {
            res.sendError(HttpServletResponse.SC_NOT_FOUND);
            return;
        }

        switch (path) {
            case "/me":
                handleMe(req, res);
                break;
            default:
                res.sendError(HttpServletResponse.SC_NOT_FOUND);
        }
    }

    private void handleMe(HttpServletRequest req, HttpServletResponse res) throws IOException {
        User user = (User) req.getAttribute("user");

        if (user == null) {
            ResponseUtil.unexpectedError(res);
            return;
        }

        UserResponseDto responseDto = new UserResponseDto(user);
        ResponseUtil.success(res, HttpServletResponse.SC_OK, responseDto);
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse res) throws IOException {
        String path = req.getPathInfo();
        if (path == null) {
            res.sendError(HttpServletResponse.SC_NOT_FOUND);
            return;
        }

        switch (path) {
            case "/signup":
                handleRegister(req, res);
                break;
            case "/signin":
                handleLogin(req, res);
                break;
            case "/signout":
                handleLogout(req, res);
                break;
            default:
                res.sendError(HttpServletResponse.SC_NOT_FOUND);
        }
    }

    private void handleRegister(HttpServletRequest req, HttpServletResponse res) throws IOException {
        AuthRequestDto dto = ValidationUtil.validateAndReturn(req, AuthRequestDto.class, res);
        if (dto == null) return;

        String username = dto.username();
        String password = dto.password();

        try {
            Pair<User, String> userStringPair = authService.register(username, password);
            User user = userStringPair.getLeft();
            final String token = userStringPair.getRight();

            // Determine client type from header
            String clientType = req.getHeader("X-Client-Type");
            if (clientType == null) {
                ResponseUtil.error(res, HttpServletResponse.SC_NOT_ACCEPTABLE, "Missing X-Client-Type header");
                return;
            }

            if (clientType.equalsIgnoreCase("web")) {
                // Send as HttpOnly cookie
                Cookie jwtCookie = new Cookie("auth_token", token);
                jwtCookie.setHttpOnly(true);
                jwtCookie.setPath("/"); // available to the entire app
                jwtCookie.setMaxAge((int) (EXPIRY_DURATION_MS / 1000L)); // 30 days in seconds
                res.addCookie(jwtCookie);
            }

            UserResponseDto userResponseDto = new UserResponseDto(user);
            JwtResponseDto jwtResponseDto = new JwtResponseDto(token);
            AuthResponseDto responseDto = new AuthResponseDto(userResponseDto, jwtResponseDto);
            ResponseUtil.success(res, HttpServletResponse.SC_CREATED, responseDto);
        } catch (UsernameAlreadyExistsException ex) {
            ResponseUtil.error(res, HttpServletResponse.SC_CONFLICT, "Username already exists");
        }
    }

    private void handleLogin(HttpServletRequest req, HttpServletResponse res) throws IOException {
        AuthRequestDto dto = ValidationUtil.validateAndReturn(req, AuthRequestDto.class, res);
        if (dto == null) return;

        String username = dto.username();
        String password = dto.password();

        try {
            Pair<User, String> userStringPair = authService.login(username, password);
            User user = userStringPair.getLeft();
            final String token = userStringPair.getRight();

            // Determine client type from header
            String clientType = req.getHeader("X-Client-Type");
            if (clientType == null) {
                ResponseUtil.error(res, HttpServletResponse.SC_NOT_ACCEPTABLE, "Missing X-Client-Type header");
                return;
            }

            if (clientType.equalsIgnoreCase("web")) {
                // Send as HttpOnly cookie
                Cookie jwtCookie = new Cookie("auth_token", token);
                jwtCookie.setHttpOnly(true);
                jwtCookie.setPath("/"); // available to the entire app
                jwtCookie.setMaxAge((int) (EXPIRY_DURATION_MS / 1000L)); // 30 days in seconds
                res.addCookie(jwtCookie);
            }

            UserResponseDto userResponseDto = new UserResponseDto(user);
            JwtResponseDto jwtResponseDto = new JwtResponseDto(token);
            AuthResponseDto responseDto = new AuthResponseDto(userResponseDto, jwtResponseDto);
            ResponseUtil.success(res, HttpServletResponse.SC_CREATED, responseDto);
        } catch (UserNotFoundException | CredentialsNotValidException ex) {
            ResponseUtil.error(res, HttpServletResponse.SC_UNAUTHORIZED, "Credentials not valid");
        }
    }

    private void handleLogout(HttpServletRequest req, HttpServletResponse res) throws IOException {
        // Check filter attributes
        User user = (User) req.getAttribute("user");
        if (user == null) {
            ResponseUtil.unexpectedError(res);
            return;
        }

        String token = (String) req.getAttribute("token");
        if (token == null) {
            ResponseUtil.unexpectedError(res);
            return;
        }

        // Logic
        authService.logout(token);
        ResponseUtil.ok(res);
    }
}