package dev.kratess.mychat.api;

import lombok.Getter;
import lombok.RequiredArgsConstructor;

@Getter
@RequiredArgsConstructor
public class ApiError implements ApiResponse {
    private final String status;
    private String message;
}