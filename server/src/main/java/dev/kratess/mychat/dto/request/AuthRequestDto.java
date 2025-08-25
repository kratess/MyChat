package dev.kratess.mychat.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record AuthRequestDto(
        @NotBlank(message = "must not be blank")
        @Size(min = 4, max = 32, message = "must be between 4 and 32 characters")
        String username,

        @NotBlank(message = "must not be blank")
        @Size(min = 8, max = 32, message = "must be between 8 and 32 characters")
        String password) {
}
