package dev.kratess.mychat.dto.response;

public record AuthResponseDto(UserResponseDto user, JwtResponseDto jwt) {
}