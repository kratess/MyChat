package dev.kratess.mychat.servlet.api;

import dev.kratess.mychat.dao.UserDao;
import dev.kratess.mychat.dao.UserDaoJdbcImpl;
import dev.kratess.mychat.dto.request.UserUsernameRequestDto;
import dev.kratess.mychat.dto.response.UserResponseDto;
import dev.kratess.mychat.entity.User;
import dev.kratess.mychat.util.ResponseUtil;
import dev.kratess.mychat.util.ValidationUtil;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import java.io.IOException;

@WebServlet("/api/user")
public class UserServlet extends HttpServlet {

    private UserDao userDao;

    @Override
    public void init() throws ServletException {
        // Initialize dao
        this.userDao = new UserDaoJdbcImpl();
    }

    @Override
    protected void doPatch(HttpServletRequest req, HttpServletResponse res) throws IOException {
        // Check filter attributes
        User user = (User) req.getAttribute("user");
        if (user == null) {
            ResponseUtil.unexpectedError(res);
            return;
        }

        String a = req.getParameter("username");
        System.out.println("--a-- " + a);

        // Get dto values
        UserUsernameRequestDto dto = ValidationUtil.validateAndReturn(req, UserUsernameRequestDto.class, res);
        if (dto == null) return;

        String username = dto.username();

        user.setUsername(username);
        boolean ok = userDao.updateUsername(user);
        if (ok) {
            UserResponseDto responseDto = new UserResponseDto(user);
            ResponseUtil.success(res, HttpServletResponse.SC_OK, responseDto);
        } else {
            ResponseUtil.unexpectedError(res);
        }
    }

}