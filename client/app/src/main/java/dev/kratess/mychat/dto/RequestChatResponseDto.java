package dev.kratess.mychat.dto;

import java.util.UUID;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class RequestChatResponseDto {
    private int userId;
    private UUID chatId;
    private String username;
}