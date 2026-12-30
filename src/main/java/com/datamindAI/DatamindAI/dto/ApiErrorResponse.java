package com.datamindAI.DatamindAI.dto;

import java.time.Instant;

public record ApiErrorResponse(
        String message, Instant timestamp) {

    public ApiErrorResponse(String message) {
        this(message, Instant.now());
    }
}