
package com.datamindAI.DatamindAI.dto;

public record ChatResponse(
        String sessionId,
        String response,
        boolean confirmationRequired
) {
}
