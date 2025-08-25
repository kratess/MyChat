package dev.kratess.mychat.dao;

import dev.kratess.mychat.entity.Chat;
import dev.kratess.mychat.entity.ChatRequest;
import dev.kratess.mychat.entity.User;
import org.apache.commons.lang3.tuple.Pair;

import java.util.Date;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ChatRequestDao {

    Optional<ChatRequest> find(int userId, UUID chatId);

    Optional<List<Pair<Chat, User>>> findRecentByChatId(UUID chatId, Date before, int limit);

    boolean save(ChatRequest chatRequest);

    boolean acceptAllRequests(UUID chatId);

    boolean delete(ChatRequest chatRequest);

}