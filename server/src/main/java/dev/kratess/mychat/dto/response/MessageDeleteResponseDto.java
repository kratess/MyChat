package dev.kratess.mychat.dto.response;

import dev.kratess.mychat.entity.Message;

import java.util.UUID;

public record MessageDeleteResponseDto(UUID messageId) {

    public MessageDeleteResponseDto(Message message) {
        this(message.getId());
    }

}
