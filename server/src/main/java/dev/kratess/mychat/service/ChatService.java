package dev.kratess.mychat.service;

import dev.kratess.mychat.entity.Chat;
import dev.kratess.mychat.entity.ChatRequest;
import dev.kratess.mychat.entity.Message;
import dev.kratess.mychat.entity.User;
import dev.kratess.mychat.model.ChatRole;

import java.util.Optional;

public interface ChatService {
    boolean request(ChatRequest chatRequest);

    boolean postMessage(Chat chat, User user, Message message);

    boolean deleteMessage(Chat chat, Message message);

    boolean containsUser(Chat chat, User user);

    Optional<ChatRole> getUserRole(Chat chat, User user);

    boolean canUserManageRequests(Chat chat, User user);
}
