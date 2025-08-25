package dev.kratess.mychat.dao;

import dev.kratess.mychat.entity.Chat;
import dev.kratess.mychat.entity.UserChat;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface UserChatDao {

    boolean save(UserChat userChat);

    Optional<UserChat> findByUserIdAndChatId(int userId, UUID chatId);

    Optional<List<UserChat>> findAllByChatId(Chat chat);

    boolean delete(UserChat userChat);

}