package dev.kratess.mychat.dto.response;

import dev.kratess.mychat.entity.Chat;
import dev.kratess.mychat.entity.User;

import java.util.UUID;

public record RequestChatResponseDto(int userId, UUID chatId, String username) {
    public RequestChatResponseDto(Chat chat, User user) {
        this(user.getId(), chat.getId(), user.getUsername());
    }
}
