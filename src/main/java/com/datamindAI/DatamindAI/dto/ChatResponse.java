
package com.datamindAI.DatamindAI.dto;

import java.util.UUID;

public record ChatResponse(
        UUID conversationId,
        String sessionId,
        String response,
        boolean confirmationRequired,
        String downloadUrl,
        String fileName,
        String fileFormat
) {

    // Backward-compatible constructor for existing chat responses.
    public ChatResponse(
            UUID conversationId,
            String sessionId,
            String response,
            boolean confirmationRequired) {

        this(
                conversationId,
                sessionId,
                response,
                confirmationRequired,
                null,
                null,
                null
        );
    }
}
