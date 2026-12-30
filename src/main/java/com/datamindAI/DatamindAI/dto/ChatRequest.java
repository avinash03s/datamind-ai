
package com.datamindAI.DatamindAI.dto;

import jakarta.validation.constraints.NotBlank;

import java.util.List;
import java.util.UUID;

// conversationId identifies the chat in the application database.
// sessionId identifies the existing ADK agent session.
// attachmentIds identifies images attached to the current message.
public record ChatRequest(
        @NotBlank(message = "Message cannot be empty")
        String message,

        String sessionId,

        UUID conversationId,

        List<UUID> attachmentIds
) {
}
