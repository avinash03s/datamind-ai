package com.datamindAI.DatamindAI.service;

import com.datamindAI.DatamindAI.dto.ChatResponse;
import com.google.adk.runner.Runner;
import com.google.genai.types.Content;
import com.google.genai.types.Part;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class DatabaseAgentService {

    private static final Logger log = LoggerFactory.getLogger(DatabaseAgentService.class);
    private static final String APP_NAME = "datamind_ai";

    private final Runner runner;
    private final SqlConfirmationService confirmationService;

    public ChatResponse chat(String userId, String sessionId, String message) {

        String text = message.trim();

        if (text.equalsIgnoreCase("confirm")) {
            return new ChatResponse(sessionId, confirmationService.confirm(), false);
        }
        if (text.equalsIgnoreCase("cancel")) {
            return new ChatResponse(sessionId, confirmationService.cancel(), false);
        }

        try {
            confirmationService.clearPendingQuery();

            if (sessionId == null || sessionId.isBlank()) {
                sessionId = runner.sessionService()
                        .createSession(APP_NAME, userId)
                        .blockingGet()
                        .id();
            }

            StringBuilder response = new StringBuilder();

            runner.runAsync(userId, sessionId, Content.fromParts(Part.fromText(text)))
                    .blockingForEach(event -> {
                        if (event.finalResponse() && event.content().isPresent()) {
                            response.append(event.stringifyContent());
                        }
                    });

            if (response.isEmpty()) {
                response.append("No response. Please try again.");
            }

            return new ChatResponse(sessionId, response.toString(), confirmationService.isConfirmationPending());

        } catch (Exception exception) {
            log.error("Agent error", exception);
            return new ChatResponse(sessionId, "Error: " + exception.getMessage(), false);
        }
    }
}