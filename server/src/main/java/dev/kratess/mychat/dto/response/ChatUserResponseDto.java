package dev.kratess.mychat.dto.response;

import dev.kratess.mychat.model.ChatRole;

public record ChatUserResponseDto(ChatResponseDto chat, ChatRole role, int userId, boolean pendingRequest) {
}
