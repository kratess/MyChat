package dev.kratess.mychat.dao;

import dev.kratess.mychat.entity.Chat;
import dev.kratess.mychat.entity.UserChat;
import dev.kratess.mychat.model.ChatRole;
import dev.kratess.mychat.util.DataSourceUtil;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public class UserChatDaoImpl implements UserChatDao {
    private final DataSource dataSource;

    public UserChatDaoImpl() {
        this.dataSource = DataSourceUtil.getDataSource();
    }

    @Override
    public boolean save(UserChat userChat) {
        String sql = "INSERT INTO users_chats (user_id, chat_id, role) VALUES (?, ?, ?)";

        try (Connection connection = dataSource.getConnection();
             PreparedStatement stmt = connection.prepareStatement(sql)) {

            stmt.setInt(1, userChat.getUserId());
            stmt.setString(2, userChat.getChatId().toString());
            stmt.setString(3, userChat.getRole().toString());

            int rowsInserted = stmt.executeUpdate();
            return rowsInserted > 0;

        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }

    @Override
    public Optional<UserChat> findByUserIdAndChatId(int userId, UUID chatId) {
        String sql = "SELECT user_id, chat_id, role FROM users_chats WHERE user_id = ? AND chat_id = ?";

        try (Connection connection = dataSource.getConnection();
             PreparedStatement stmt = connection.prepareStatement(sql)) {

            stmt.setInt(1, userId);
            stmt.setString(2, chatId.toString());

            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    UserChat userChat = new UserChat(
                            rs.getInt("user_id"),
                            UUID.fromString(rs.getString("chat_id")),
                            ChatRole.valueOf(rs.getString("role"))
                    );
                    return Optional.of(userChat);
                }
            }

        } catch (SQLException e) {
            e.printStackTrace();
        }

        return Optional.empty();
    }

    @Override
    public Optional<List<UserChat>> findAllByChatId(Chat chat) {
        String sql = "SELECT user_id, chat_id, role FROM users_chats WHERE chat_id = ?";
        List<UserChat> userChats = new ArrayList<>();

        try (Connection connection = dataSource.getConnection();
             PreparedStatement stmt = connection.prepareStatement(sql)) {

            stmt.setString(1, chat.getId().toString());

            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    UserChat userChat = new UserChat(
                            rs.getInt("user_id"),
                            UUID.fromString(rs.getString("chat_id")),
                            ChatRole.valueOf(rs.getString("role"))
                    );
                    userChats.add(userChat);
                }
            }

            return Optional.of(userChats);
        } catch (SQLException e) {
            e.printStackTrace();
            return Optional.empty();
        }
    }

    @Override
    public boolean delete(UserChat userChat) {
        String sql = "DELETE FROM users_chats WHERE user_id = ? AND chat_id = ?";

        try (Connection connection = dataSource.getConnection();
             PreparedStatement stmt = connection.prepareStatement(sql)) {

            stmt.setInt(1, userChat.getUserId());
            stmt.setString(2, userChat.getChatId().toString());

            int rowsDeleted = stmt.executeUpdate();
            return rowsDeleted > 0;

        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }

}