package dev.kratess.mychat.dto.request;

import jakarta.validation.constraints.*;

import java.util.Date;

public record RequestChatRetrieveRequestDto(
        @NotBlank(message = "must not be blank")
        @Size(min = 36, max = 36, message = "must be a valid UUID string (36 characters)")
        String chatId,

        Long before,

        @NotNull(message = "must not be null")
        @Min(value = 1, message = "must be at least 1")
        @Max(value = 100, message = "must be at most 100")
        Integer limit) {
}
