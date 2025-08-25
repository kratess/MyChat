package dev.kratess.mychat.dto.response;

import dev.kratess.mychat.entity.UserChat;
import dev.kratess.mychat.model.ChatRole;

public record UserChatResponseDto(ChatRole role) {
    public UserChatResponseDto(UserChat chatRole) {
        this(chatRole.getRole());
    }
}
