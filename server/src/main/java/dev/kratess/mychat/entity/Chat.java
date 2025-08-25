package dev.kratess.mychat.entity;

import dev.kratess.mychat.model.ChatType;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Getter;
import lombok.Setter;

import java.util.UUID;

@Getter
@Setter
@Builder
@AllArgsConstructor
public class Chat {
    @Builder.Default
    private UUID id = UUID.randomUUID();
    private String name;
    @Builder.Default
    private String description = null;
    @Builder.Default
    private boolean isPublic = true;

    public Chat(String name, String description, boolean isPublic) {
        this.id = UUID.randomUUID();
        this.name = name;
        this.description = description;
        this.isPublic = isPublic;
    }
}