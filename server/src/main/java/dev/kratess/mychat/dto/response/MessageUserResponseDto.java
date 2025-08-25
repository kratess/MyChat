package dev.kratess.mychat.dto.response;

public record MessageUserResponseDto(MessageResponseDto message, UserResponseDto user, UserChatResponseDto relation) {
}

