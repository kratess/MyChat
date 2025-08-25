package dev.kratess.mychat.api;

import lombok.AllArgsConstructor;
import lombok.Data;

@Data
@AllArgsConstructor
public class SseEvent<T> {
    private String type;
    private long timestamp;
    private T data;
}