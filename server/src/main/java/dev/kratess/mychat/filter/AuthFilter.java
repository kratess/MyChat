package dev.kratess.mychat.filter;

import dev.kratess.mychat.dao.JwtDao;
import dev.kratess.mychat.dao.JwtDaoJdbcImpl;
import dev.kratess.mychat.dao.UserDao;
import dev.kratess.mychat.dao.UserDaoJdbcImpl;
import dev.kratess.mychat.entity.Jwt;
import dev.kratess.mychat.entity.User;
import dev.kratess.mychat.service.JwtService;
import dev.kratess.mychat.service.JwtServiceImpl;
import dev.kratess.mychat.util.ResponseUtil;
import dev.kratess.mychat.util.exception.UserNotFoundException;
import jakarta.servlet.*;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;
import java.util.Optional;

//@WebFilter(value = {"/auth/logout", "/auth/me", "/api/*"}, asyncSupported = true)
public class AuthFilter implements Filter {

    private JwtService jwtService;
    private UserDao userDao;
    private JwtDao jwtDao;

    @Override
    public void init(FilterConfig filterConfig) throws ServletException {
        // Initialize service
        jwtService = JwtServiceImpl.getInstance();

        // Initialize dao
        userDao = new UserDaoJdbcImpl();
        jwtDao = new JwtDaoJdbcImpl();
    }

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain) throws IOException,
            ServletException {

        HttpServletRequest req = (HttpServletRequest) request;
        HttpServletResponse res = (HttpServletResponse) response;

        // Retrieve token based on type of client
        String token = null;

        String clientType = req.getHeader("X-Client-Type");
        if (clientType == null) {
            ResponseUtil.error(
                    res,
                    HttpServletResponse.SC_NOT_ACCEPTABLE,
                    "Missing X-Client-Type header"
            );
            return;
        }

        if (clientType.equalsIgnoreCase("web")) {
            if (req.getCookies() != null) {
                for (Cookie cookie : req.getCookies()) {
                    if ("auth_token".equals(cookie.getName())) {
                        token = cookie.getValue();
                        break;
                    }
                }
            }

            if (token == null) {
                ResponseUtil.error(
                        res,
                        HttpServletResponse.SC_UNAUTHORIZED,
                        "Missing auth_token cookie"
                );
                return;
            }
        } else {
            String authHeader = req.getHeader("Authorization");
            if (authHeader == null || !authHeader.startsWith("Bearer ")) {
                ResponseUtil.error(
                        res,
                        HttpServletResponse.SC_UNAUTHORIZED,
                        "Missing or invalid Authorization header"
                );
                return;
            }
            token = authHeader.substring(7);
        }

        // Check token and retrieve user
        String subject = jwtService.extractSubject(token);

        // Check if jwt is in whitelist. Should be done in redis to boost performance
        Optional<Jwt> jwtOptional = jwtDao.findByToken(token);

        if (subject == null || jwtOptional.isEmpty()) {
            ResponseUtil.error(res, HttpServletResponse.SC_UNAUTHORIZED, "Invalid token");
            return;
        }

        try {
            User user = userDao.findById(Integer.parseInt(subject)).orElseThrow(UserNotFoundException::new);

            req.setAttribute("user", user);
            req.setAttribute("token", token);

            chain.doFilter(request, response);
        } catch (NumberFormatException | UserNotFoundException e) {
            ResponseUtil.unexpectedError(res);
        }
    }
}