package dev.kratess.mychat.dto.request;

import jakarta.validation.constraints.Size;

public record ChatRetrieveRequestDto(
        @Size(min = 36, max = 36, message = "must be a valid UUID string (36 characters)")
        String chatId,

        Long before,

        @Size(min = 1, max = 32, message = "must be between 1 and 32 characters")
        String search) {
}
