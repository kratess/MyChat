package dev.kratess.mychat.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.util.UUID;

public record MessageCreateRequestDto(
        @NotBlank(message = "must not be blank")
        @Size(min = 36, max = 36, message = "must be a valid UUID string (36 characters)")
        String chatId,

        @NotBlank(message = "must not be blank")
        @Size(min = 1, max = 256, message = "must be between 1 and 256 characters")
        String content) {
}
