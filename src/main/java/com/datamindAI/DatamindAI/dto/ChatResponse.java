
package com.datamindAI.DatamindAI.dto;

import java.util.UUID;

public record ChatResponse(
        UUID conversationId,
        String sessionId,
        String response,
        boolean confirmationRequired
) {
}
