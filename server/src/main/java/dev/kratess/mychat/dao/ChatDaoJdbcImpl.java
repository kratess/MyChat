package dev.kratess.mychat.dao;

import dev.kratess.mychat.entity.Chat;
import dev.kratess.mychat.entity.User;
import dev.kratess.mychat.model.ChatRole;
import dev.kratess.mychat.util.DataSourceUtil;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.*;
import java.util.stream.Collectors;

public class ChatDaoJdbcImpl implements ChatDao {

    private final DataSource dataSource;

    public ChatDaoJdbcImpl() {
        this.dataSource = DataSourceUtil.getDataSource();
    }

    @Override
    public boolean save(Chat chat, User user) {
        String chatInsertSql = "INSERT INTO chats (ID, name, description, is_public) VALUES (?, ?, ?, ?)";
        String userChatInsertSql = "INSERT INTO users_chats (user_id, chat_id, role) VALUES (?, ?, ?)";

        try (Connection connection = dataSource.getConnection()) {
            // Begin transaction
            connection.setAutoCommit(false);

            // Insert into chats table
            try (PreparedStatement chatStmt = connection.prepareStatement(chatInsertSql)) {
                chatStmt.setString(1, chat.getId().toString());
                chatStmt.setString(2, chat.getName().toLowerCase());
                chatStmt.setString(3, chat.getDescription());
                chatStmt.setBoolean(4, chat.isPublic());
                int chatRows = chatStmt.executeUpdate();
                if (chatRows == 0) {
                    connection.rollback();
                    throw new SQLException("Inserting chat failed, no rows affected.");
                }
            }

            // Insert into users_chats table
            try (PreparedStatement userChatStmt = connection.prepareStatement(userChatInsertSql)) {
                userChatStmt.setInt(1, user.getId());
                userChatStmt.setString(2, chat.getId().toString());
                userChatStmt.setString(3, ChatRole.OWNER.toString());
                int userChatRows = userChatStmt.executeUpdate();
                if (userChatRows == 0) {
                    connection.rollback();
                    throw new SQLException("Inserting user_chat failed, no rows affected.");
                }
            }

            // Commit transaction if both inserts succeeded
            connection.commit();
            return true;

        } catch (SQLException e) {
            e.printStackTrace();
            // Rollback on any failure
            try (Connection connection = dataSource.getConnection()) {
                connection.rollback();
            } catch (SQLException rollbackEx) {
                rollbackEx.printStackTrace();
            }
            return false;
        }
    }

    @Override
    public boolean update(Chat chat) {
        String updateSql = "UPDATE chats SET name = ?, description = ?, is_public = ? WHERE ID = ?";

        try (Connection connection = dataSource.getConnection();
             PreparedStatement stmt = connection.prepareStatement(updateSql)) {

            stmt.setString(1, chat.getName().toLowerCase());
            stmt.setString(2, chat.getDescription());
            stmt.setBoolean(3, chat.isPublic());
            stmt.setString(4, chat.getId().toString());

            int affectedRows = stmt.executeUpdate();

            return affectedRows > 0; // true if at least one row was updated

        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }

    @Override
    public Optional<Chat> findById(UUID id) {
        String sql = "SELECT id, name, description, is_public FROM chats WHERE id = ?";

        try (Connection connection = dataSource.getConnection();
             PreparedStatement stmt = connection.prepareStatement(sql)) {

            stmt.setString(1, id.toString());

            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    Chat chat = new Chat(
                            UUID.fromString(rs.getString("id")),
                            rs.getString("name"),
                            rs.getString("description"),
                            rs.getBoolean("is_public")
                    );
                    return Optional.of(chat);
                } else {
                    return Optional.empty();
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
            return Optional.empty();
        }
    }

    @Override
    public Optional<Chat> findByNameIgnoreCase(String name) {
        String sql = "SELECT id, name, description, is_public FROM chats WHERE name = ?";

        try (Connection connection = dataSource.getConnection();
             PreparedStatement stmt = connection.prepareStatement(sql)) {

            stmt.setString(1, name.toLowerCase());

            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    Chat chat = new Chat(
                            UUID.fromString(rs.getString("id")),
                            rs.getString("name"),
                            rs.getString("description"),
                            rs.getBoolean("is_public")
                    );
                    return Optional.of(chat);
                } else {
                    return Optional.empty();
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
            return Optional.empty();
        }
    }

    @Override
    public Optional<LinkedHashMap<Chat, Integer>> findUserChatsPreviewOrderedByLastMessage(User user) {
        String sql = """
                SELECT c.id, c.name, c.description, c.is_public,
                       MAX(m.created_at) AS last_message_time,
                       COUNT(m.id) AS total_messages
                FROM chats c
                JOIN users_chats uc ON c.id = uc.chat_id
                LEFT JOIN messages m ON c.id = m.chat_id
                WHERE uc.user_id = ?
                GROUP BY c.id, c.name
                ORDER BY last_message_time DESC
                """;

        LinkedHashMap<Chat, Integer> chatInfoMap = new LinkedHashMap<>();

        try (Connection connection = dataSource.getConnection();
             PreparedStatement stmt = connection.prepareStatement(sql)) {

            stmt.setInt(1, user.getId());

            try (ResultSet rs = stmt.executeQuery()) {
                while (rs.next()) {
                    Chat chat = new Chat(
                            UUID.fromString(rs.getString("id")),
                            rs.getString("name"),
                            rs.getString("description"),
                            rs.getBoolean("is_public")
                    );
                    int totalMessages = rs.getInt("total_messages");

                    chatInfoMap.put(chat, totalMessages);
                }
            }

            return Optional.of(chatInfoMap);
        } catch (SQLException e) {
            e.printStackTrace();
            return Optional.empty();
        }
    }

    public Optional<List<Chat>> findChatsRanked(String search) {
        String chatSql = """
                SELECT c.id, c.name, c.description, c.is_public
                FROM chats c
                """;

        String messageSql = """
                SELECT content
                FROM messages
                WHERE chat_id = ?
                ORDER BY created_at DESC
                LIMIT 100
                """;

        Map<Chat, Integer> chatRankMap = new HashMap<>();

        try (Connection connection = dataSource.getConnection();
             PreparedStatement chatStmt = connection.prepareStatement(chatSql)) {

            try (ResultSet chatRs = chatStmt.executeQuery()) {
                while (chatRs.next()) {
                    UUID chatId = UUID.fromString(chatRs.getString("id"));
                    String name = chatRs.getString("name");
                    String description = chatRs.getString("description");
                    boolean isPublic = chatRs.getBoolean("is_public");

                    Chat chat = new Chat(chatId, name, description, isPublic);

                    int rank = 0;

                    if (search != null && !search.isEmpty()) {
                        if (name != null && name.toLowerCase().contains(search.toLowerCase())) {
                            rank += 100;
                        }
                        if (description != null && description.toLowerCase().contains(search.toLowerCase())) {
                            rank += 20;
                        }
                    }

                    // Fetch last 100 messages to increase rank
                    try (PreparedStatement msgStmt = connection.prepareStatement(messageSql)) {
                        msgStmt.setString(1, chatId.toString());

                        try (ResultSet msgRs = msgStmt.executeQuery()) {
                            while (msgRs.next()) {
                                String content = msgRs.getString("content");
                                if (search != null && !search.isEmpty() &&
                                        content != null && content.toLowerCase().contains(search.toLowerCase())) {
                                    rank += 1;
                                }
                            }
                        }
                    }

                    chatRankMap.put(chat, rank);
                }
            }

            // Sort chats by rank (descending) and collect only Chat objects into a list
            List<Chat> sortedChats = chatRankMap.entrySet().stream()
                    .filter(entry -> entry.getValue() > 0) // only include chats with rank > 0
                    .sorted(Map.Entry.<Chat, Integer>comparingByValue(Comparator.reverseOrder()))
                    .map(Map.Entry::getKey)
                    .collect(Collectors.toList());

            return Optional.of(sortedChats);

        } catch (SQLException e) {
            e.printStackTrace();
            return Optional.empty();
        }
    }

    @Override
    public boolean delete(Chat chat) {
        String deleteSql = "DELETE FROM chats WHERE ID = ?";

        try (Connection connection = dataSource.getConnection();
             PreparedStatement stmt = connection.prepareStatement(deleteSql)) {

            stmt.setString(1, chat.getId().toString());

            int affectedRows = stmt.executeUpdate();

            return affectedRows > 0; // true if at least one row was deleted

        } catch (SQLException e) {
            e.printStackTrace();
            return false;
        }
    }

}