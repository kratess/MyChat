package dev.kratess.mychat.dto;

import java.util.UUID;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class ChatPreviewResponseDto {
    private UUID id;
    private String name;
    private String description;
    private boolean isPublic;
    private int messageCount;
}