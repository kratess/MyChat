package dev.kratess.mychat.dto.response;

import dev.kratess.mychat.entity.Message;

import java.util.Date;
import java.util.UUID;

public record MessageResponseDto(UUID id, UUID chatId, String content, int userId, Date createdAt) {
    public MessageResponseDto(Message message) {
        this(message.getId(), message.getChatId(), message.getContent(), message.getUserId(), message.getCreatedAt());
    }
}
