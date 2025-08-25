package dev.kratess.mychat.dto;

import androidx.annotation.Nullable;

import java.util.UUID;

import dev.kratess.mychat.entity.User;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class UserResponseDto {
    private Integer id;
    private String username;
    @Nullable
    private UUID propic;

    public UserResponseDto(User user) {
        this.id = user.getId();
        this.username = user.getUsername();
        this.propic = user.getPropic();
    }
}