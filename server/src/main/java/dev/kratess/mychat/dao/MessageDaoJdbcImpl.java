package dev.kratess.mychat.dao;

import dev.kratess.mychat.entity.Message;
import dev.kratess.mychat.entity.User;
import dev.kratess.mychat.entity.UserChat;
import dev.kratess.mychat.model.ChatRole;
import dev.kratess.mychat.util.DataSourceUtil;
import org.apache.commons.lang3.tuple.Triple;

import javax.sql.DataSource;
import java.sql.*;
import java.util.Date;
import java.util.*;

public class MessageDaoJdbcImpl implements MessageDao {

    private final DataSource dataSource;

    public MessageDaoJdbcImpl() {
        this.dataSource = DataSourceUtil.getDataSource();
    }

    @Override
    public boolean save(Message message) {
        String sql = "INSERT INTO messages (ID, chat_id, content, user_id, created_at) VALUES (?, ?, ?, ?, ?)";

        try (Connection connection = dataSource.getConnection();
             PreparedStatement stmt = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {

            stmt.setString(1, message.getId().toString());
            stmt.setString(2, message.getChatId().toString());
            stmt.setString(3, message.getContent());
            stmt.setInt(4, message.getUserId());
            stmt.setTimestamp(5, new Timestamp(message.getCreatedAt().getTime()));

            int affectedRows = stmt.executeUpdate();
            if (affectedRows == 0) {
                throw new SQLException("Creating message failed, no rows affected.");
            }

            try (ResultSet generatedKeys = stmt.getGeneratedKeys()) {
                if (generatedKeys.next()) {
                    message.setId(UUID.fromString(generatedKeys.getString(1))); // set generated message ID
                }
            }

            return true;
        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }

    @Override
    public Optional<Message> findById(UUID messageId) {
        String sql = "SELECT * FROM messages WHERE ID = ?";

        try (Connection connection = dataSource.getConnection();
             PreparedStatement stmt = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {

            stmt.setString(1, messageId.toString());

            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    Message message = new Message(
                            UUID.fromString(rs.getString("ID")),
                            UUID.fromString(rs.getString("chat_id")),
                            rs.getString("content"),
                            rs.getInt("user_id"),
                            rs.getDate("created_at")
                    );
                    return Optional.of(message);
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }

        return Optional.empty();
    }

    @Override
    public Optional<List<Triple<Message, User, UserChat>>> findMessages(UUID chatId, Date before, int limit) {
        String sql = """
                SELECT m.ID, m.chat_id, m.content, m.user_id, u.username, u.propic, m.created_at,
                       uc.user_id AS uc_user_id, uc.chat_id AS uc_chat_id, uc.role
                FROM messages m
                JOIN users u ON m.user_id = u.id
                LEFT JOIN users_chats uc ON m.user_id = uc.user_id AND m.chat_id = uc.chat_id
                WHERE m.chat_id = ?\s
                """;

        if (before != null) {
            sql += "AND m.created_at < ? ";
        }

        sql += "ORDER BY m.created_at DESC LIMIT ?";

        List<Triple<Message, User, UserChat>> messages = new ArrayList<>();

        try (Connection connection = dataSource.getConnection();
             PreparedStatement stmt = connection.prepareStatement(sql)) {

            stmt.setString(1, chatId.toString());

            if (before != null) {
                stmt.setTimestamp(2, new Timestamp(before.getTime()));
                stmt.setInt(3, limit);
            } else {
                stmt.setInt(2, limit);
            }

            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    Message message = new Message(
                            UUID.fromString(rs.getString("ID")),
                            UUID.fromString(rs.getString("chat_id")),
                            rs.getString("content"),
                            rs.getInt("user_id"),
                            rs.getTimestamp("created_at")
                    );

                    User user = new User(
                            rs.getInt("user_id"),
                            rs.getString("username"),
                            rs.getString("propic") != null ? UUID.fromString(rs.getString("propic")) : null
                    );

                    UserChat userChat = null;
                    if (rs.getObject("uc_user_id") != null) {
                        userChat = new UserChat(
                                rs.getInt("uc_user_id"),
                                UUID.fromString(rs.getString("uc_chat_id")),
                                ChatRole.valueOf(rs.getString("role"))
                        );
                    } else {
                        userChat = new UserChat(
                                rs.getInt("user_id"),
                                UUID.fromString(rs.getString("chat_id")),
                                ChatRole.USER
                        );
                    }

                    messages.add(Triple.of(message, user, userChat));
                }
            }

            // Reverse if needed to get chronological order
            Collections.reverse(messages);

            return Optional.of(messages);

        } catch (SQLException e) {
            e.printStackTrace();
            return Optional.empty();
        }
    }

    @Override
    public boolean delete(Message message) {
        String sql = "DELETE FROM messages WHERE ID = ?";

        try (Connection connection = dataSource.getConnection();
             PreparedStatement stmt = connection.prepareStatement(sql)) {

            stmt.setString(1, message.getId().toString());

            int affectedRows = stmt.executeUpdate();
            return affectedRows > 0; // true if at least one row was deleted

        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }

}