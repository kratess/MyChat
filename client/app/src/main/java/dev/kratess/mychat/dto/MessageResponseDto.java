package dev.kratess.mychat.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Date;
import java.util.UUID;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class MessageResponseDto {
    private UUID id;
    private UUID chatId;
    private String content;
    private int userId;
    private Date createdAt;
}