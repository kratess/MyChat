package dev.kratess.mychat.entity;

import dev.kratess.mychat.model.ChatRole;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.Setter;

import java.util.UUID;

@Getter
@Setter
@Builder
@AllArgsConstructor
public class UserChat {
    private int userId;
    private UUID chatId;
    private ChatRole role;
}