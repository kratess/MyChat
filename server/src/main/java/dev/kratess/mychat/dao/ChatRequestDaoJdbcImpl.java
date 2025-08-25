package dev.kratess.mychat.dao;

import dev.kratess.mychat.entity.Chat;
import dev.kratess.mychat.entity.ChatRequest;
import dev.kratess.mychat.entity.User;
import dev.kratess.mychat.model.ChatRole;
import dev.kratess.mychat.util.DataSourceUtil;
import org.apache.commons.lang3.tuple.Pair;

import javax.sql.DataSource;
import java.sql.*;
import java.util.Date;
import java.util.*;

public class ChatRequestDaoJdbcImpl implements ChatRequestDao {

    private final DataSource dataSource;

    public ChatRequestDaoJdbcImpl() {
        this.dataSource = DataSourceUtil.getDataSource();
    }

    @Override
    public Optional<ChatRequest> find(int userId, UUID chatId) {
        String sql = "SELECT user_id, chat_id, created_at FROM chats_requests WHERE user_id = ? AND chat_id = ?";

        try (Connection connection = dataSource.getConnection();
             PreparedStatement stmt = connection.prepareStatement(sql)) {

            stmt.setInt(1, userId);
            stmt.setString(2, chatId.toString());

            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    ChatRequest chatRequest = new ChatRequest(
                            rs.getInt("user_id"),
                            UUID.fromString(rs.getString("chat_id")),
                            rs.getTimestamp("created_at")
                    );
                    return Optional.of(chatRequest);
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }

        return Optional.empty();
    }

    @Override
    public Optional<List<Pair<Chat, User>>> findRecentByChatId(UUID chatId, Date before, int limit) {
        String sql = "SELECT " +
                "cr.user_id, cr.chat_id, cr.created_at, " +
                "c.name AS chat_name, c.description AS chat_description, c.is_public, " +
                "u.username, u.propic " + // add other user fields as needed
                "FROM chats_requests cr " +
                "JOIN chats c ON cr.chat_id = c.ID " +
                "JOIN users u ON cr.user_id = u.id " +
                "WHERE cr.chat_id = ? ";

        if (before != null) sql += "AND cr.created_at < ? ";
        sql += "ORDER BY cr.created_at DESC LIMIT ?";

        List<Pair<Chat, User>> result = new ArrayList<>();

        try (Connection connection = dataSource.getConnection();
             PreparedStatement stmt = connection.prepareStatement(sql)) {

            stmt.setString(1, chatId.toString());

            int paramIndex = 2;
            if (before != null) {
                stmt.setTimestamp(paramIndex++, new Timestamp(before.getTime()));
            }
            stmt.setInt(paramIndex, limit);

            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    Chat chat = new Chat(
                            chatId,
                            rs.getString("chat_name"),
                            rs.getString("chat_description"),
                            rs.getBoolean("is_public")
                    );

                    User user = new User(
                            rs.getInt("user_id"),
                            rs.getString("username"),
                            rs.getString("propic") != null ?UUID.fromString(rs.getString("propic")) : null
                    );

                    result.add(Pair.of(chat, user));
                }
            }

            return Optional.of(result);

        } catch (SQLException e) {
            e.printStackTrace();
            return Optional.empty();
        }
    }

    @Override
    public boolean save(ChatRequest chatRequest) {
        String sql = "INSERT INTO chats_requests (user_id, chat_id, created_at) VALUES (?, ?, ?)";

        try (Connection connection = dataSource.getConnection();
             PreparedStatement stmt = connection.prepareStatement(sql)) {

            stmt.setInt(1, chatRequest.getUserId());
            stmt.setString(2, chatRequest.getChatId().toString());
            stmt.setTimestamp(3, new Timestamp(chatRequest.getCreatedAt().getTime()));

            int affectedRows = stmt.executeUpdate();
            if (affectedRows == 0) {
                throw new SQLException("Creating chat failed, no rows affected.");
            }

            return true;
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }

    @Override
    public boolean acceptAllRequests(UUID chatId) {
        String selectSql = "SELECT user_id FROM chats_requests WHERE chat_id = ?";
        String deleteSql = "DELETE FROM chats_requests WHERE chat_id = ?";
        String insertSql = "INSERT INTO users_chats (user_id, chat_id, role) VALUES (?, ?, ?)";

        try (Connection connection = dataSource.getConnection()) {
            // Disable auto-commit for transaction safety
            connection.setAutoCommit(false);

            // Step 1: Fetch all user_ids for the given chatId
            List<Integer> userIds = new ArrayList<>();
            try (PreparedStatement selectStmt = connection.prepareStatement(selectSql)) {
                selectStmt.setString(1, chatId.toString());
                ResultSet rs = selectStmt.executeQuery();
                while (rs.next()) {
                    userIds.add(rs.getInt("user_id"));
                }
            }

            // Step 2: Delete all requests for this chatId
            try (PreparedStatement deleteStmt = connection.prepareStatement(deleteSql)) {
                deleteStmt.setString(1, chatId.toString());
                deleteStmt.executeUpdate();
            }

            // Step 3: Insert each user into users_chats with role 'user'
            try (PreparedStatement insertStmt = connection.prepareStatement(insertSql)) {
                for (Integer userId : userIds) {
                    insertStmt.setInt(1, userId);
                    insertStmt.setString(2, chatId.toString());
                    insertStmt.setString(3, ChatRole.USER.toString());
                    insertStmt.addBatch();
                }
                insertStmt.executeBatch();
            }

            // Commit the transaction
            connection.commit();
            return true;

        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }

    @Override
    public boolean delete(ChatRequest chatRequest) {
        String sql = "DELETE FROM chats_requests WHERE user_id = ? AND chat_id = ?";

        try (Connection connection = dataSource.getConnection();
             PreparedStatement stmt = connection.prepareStatement(sql)) {

            stmt.setInt(1, chatRequest.getUserId());
            stmt.setString(2, chatRequest.getChatId().toString());

            int affectedRows = stmt.executeUpdate();
            return affectedRows > 0; // return true if at least one row was deleted

        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }

}