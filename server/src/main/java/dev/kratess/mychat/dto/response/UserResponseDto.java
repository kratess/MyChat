package dev.kratess.mychat.dto.response;

import dev.kratess.mychat.entity.User;

import java.util.UUID;

public record UserResponseDto(Integer id, String username, UUID propic) {
    public UserResponseDto(User user) {
        this(user.getId(), user.getUsername(), user.getPropic());
    }
}
