package dev.kratess.mychat.dto.response;

import dev.kratess.mychat.entity.Chat;

import java.util.UUID;

public record ChatResponseDto(UUID id, String name, String description, boolean isPublic) {
    public ChatResponseDto(Chat chat) {
        this(chat.getId(), chat.getName(), chat.getDescription(), chat.isPublic());
    }
}
