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
public class Message {
    @Builder.Default
    private UUID id = UUID.randomUUID();
    private UUID chatId;
    private String content;
    private int userId;
    private Date createdAt;
}