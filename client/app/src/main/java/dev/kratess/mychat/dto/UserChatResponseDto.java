package dev.kratess.mychat.dto;

import dev.kratess.mychat.model.ChatRole;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class UserChatResponseDto {
    private ChatRole role;
}
