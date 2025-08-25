package dev.kratess.mychat.api;

import lombok.AllArgsConstructor;
import lombok.Data;

@Data
@AllArgsConstructor
public class ApiSuccess<T> implements ApiResponse {
    private final String status = "success";
    private T data;
}