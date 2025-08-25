package dev.kratess.mychat.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class MessageUserResponseDto {
    private MessageResponseDto message;
    private UserResponseDto user;
    private UserChatResponseDto relation;
}