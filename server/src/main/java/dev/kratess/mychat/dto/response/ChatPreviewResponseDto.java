package dev.kratess.mychat.dto.response;

import dev.kratess.mychat.entity.Chat;

import java.util.UUID;

public record ChatPreviewResponseDto(UUID id, String name, String description, boolean isPublic, int messageCount) {
    public ChatPreviewResponseDto(Chat chat, int messageCount) {
        this(chat.getId(), chat.getName(), chat.getDescription(), chat.isPublic(), messageCount);
    }
}
