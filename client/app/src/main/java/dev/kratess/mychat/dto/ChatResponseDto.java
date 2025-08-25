package dev.kratess.mychat.dto;

import androidx.annotation.Nullable;

import java.util.UUID;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class ChatResponseDto {
    private UUID id;
    private String name;
    @Nullable
    private String description;
    private boolean isPublic;
}