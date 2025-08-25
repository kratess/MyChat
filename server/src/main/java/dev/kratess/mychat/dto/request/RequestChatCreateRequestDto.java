package dev.kratess.mychat.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record RequestChatCreateRequestDto(
        @NotBlank(message = "must not be blank")
        @Size(min = 36, max = 36, message = "must be a valid UUID string (36 characters)")
        String chatId) {
}
