package dev.kratess.mychat.dto;

import dev.kratess.mychat.model.ChatRole;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class ChatUserResponseDto {

    private ChatResponseDto chat;
    private ChatRole role;
    private int userId;
    private boolean pendingRequest;

}