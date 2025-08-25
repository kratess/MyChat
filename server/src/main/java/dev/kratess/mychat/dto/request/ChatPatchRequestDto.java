package dev.kratess.mychat.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record ChatPatchRequestDto(
        @NotBlank(message = "must not be blank")
        @Size(min = 36, max = 36, message = "must be a valid UUID string (36 characters)")
        String chatId,

        @NotBlank(message = "must not be blank")
        @Size(min = 1, max = 32, message = "must be between 1 and 32 characters")
        String name,

        @Size(min = 1, max = 32, message = "must be between 1 and 128 characters")
        String description,

        @NotNull(message = "must not be null")
        Boolean isPublic) {
}
