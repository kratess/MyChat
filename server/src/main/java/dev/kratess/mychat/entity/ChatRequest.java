package dev.kratess.mychat.entity;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.Setter;

import java.util.Date;
import java.util.UUID;

@Getter
@Setter
@Builder
@AllArgsConstructor
public class ChatRequest {
    private int userId;
    private UUID chatId;
    @Builder.Default
    private Date createdAt = new Date();

    public ChatRequest(int userId, UUID chatId) {
        this.userId = userId;
        this.chatId = chatId;
        this.createdAt = new Date();
    }
}