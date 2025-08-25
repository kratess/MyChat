package dev.kratess.mychat.entity;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.Setter;

import java.util.UUID;

@Getter
@Setter
@Builder
@AllArgsConstructor
public class User {
    private int id;
    private String username;
    private String password;
    @Builder.Default
    private UUID propic = null;

    public User(int id, String username) {
        this.id = id;
        this.username = username;
    }

    public User(int id, String username, UUID propic) {
        this.id = id;
        this.username = username;
        this.propic = propic;
    }
}