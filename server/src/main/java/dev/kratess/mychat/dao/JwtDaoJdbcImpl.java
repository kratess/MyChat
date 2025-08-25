package dev.kratess.mychat.dao;

import dev.kratess.mychat.entity.Jwt;
import dev.kratess.mychat.util.DataSourceUtil;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Optional;

public class JwtDaoJdbcImpl implements JwtDao {

    private final DataSource dataSource;

    public JwtDaoJdbcImpl() {
        this.dataSource = DataSourceUtil.getDataSource();
    }

    @Override
    public void save(Jwt jwt) {
        String sqlJwt = "INSERT INTO jwts (token, user_id) VALUES (?, ?)";

        try (Connection connection = dataSource.getConnection(); PreparedStatement stmtJwt =
                connection.prepareStatement(
                sqlJwt)) {

            stmtJwt.setString(1, jwt.getToken());
            stmtJwt.setInt(2, jwt.getUserId());
            stmtJwt.executeUpdate();
        } catch (SQLException e) {
            throw new RuntimeException(e);
        }
    }

    @Override
    public Optional<Jwt> findByToken(String token) {
        String sql = "SELECT * FROM jwts WHERE token = ? LIMIT 1";

        try (Connection connection = dataSource.getConnection(); PreparedStatement stmt = connection.prepareStatement(
                sql)) {

            stmt.setString(1, token);

            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    Jwt jwt = new Jwt(rs.getString("token"), rs.getInt("user_id"));
                    return Optional.of(jwt); // User found
                }
            }

        } catch (SQLException e) {
            e.printStackTrace();
        }

        return Optional.empty();
    }

    @Override
    public void delete(String token) {
        String sql = "DELETE FROM jwts WHERE token = ?";

        try (Connection connection = dataSource.getConnection();
             PreparedStatement stmt = connection.prepareStatement(sql)) {

            stmt.setString(1, token);

            int affectedRows = stmt.executeUpdate();
            if (affectedRows == 0) {
                throw new SQLException("Deleting user failed, no rows affected. Token may not exist.");
            }

        } catch (SQLException e) {
            e.printStackTrace();
        }
    }
}