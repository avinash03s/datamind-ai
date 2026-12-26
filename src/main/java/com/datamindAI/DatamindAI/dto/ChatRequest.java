
package com.datamindAI.DatamindAI.dto;

import jakarta.validation.constraints.NotBlank;

import java.util.UUID;

/// conversationId — identify the chat in PostgreSQL (datamind_app)
/// sessionId — identify the existing session of the ADK Agent
public record ChatRequest(
        @NotBlank(message = "Message cannot be empty") String message, String sessionId, UUID conversationId) {
}
