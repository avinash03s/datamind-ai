
package com.datamindAI.DatamindAI.service;

import com.datamindAI.DatamindAI.dto.ChatResponse;
import com.datamindAI.DatamindAI.entity.ChatConversation;
import com.google.adk.runner.Runner;
import com.google.genai.types.Content;
import com.google.genai.types.Part;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.UUID;

@Service
@RequiredArgsConstructor
public class DatabaseAgentService {

    private static final Logger log = LoggerFactory.getLogger(DatabaseAgentService.class);

    private static final String APP_NAME = "datamind_ai";

    private final Runner runner;
    private final SqlConfirmationService confirmationService;
    private final ChatHistoryService chatHistoryService;

    public ChatResponse chat(String userId, String sessionId, UUID conversationId, String message) {

        String text = message.trim();

        UUID activeConversationId = conversationId;
        String activeSessionId = sessionId;

        try {

            if (activeConversationId == null) {

                // Create a new ADK session when the user starts a new conversation.
                // blockingGet() waits for session creation and returns the created session.
                activeSessionId = runner.sessionService().createSession(APP_NAME, userId).blockingGet().id();

                // Save the new conversation in the application's chat history database.
                ChatConversation conversation = chatHistoryService.createConversation(userId, text, activeSessionId);

                activeConversationId = conversation.getId();
                log.info("New chat started. Conversation ID: {}", activeConversationId);
            } else {
                // Retrieve the existing conversation and reuse its ADK session.
                ChatConversation conversation = chatHistoryService.getConversation(activeConversationId, userId);
                activeSessionId = conversation.getAdkSessionId();
            }

            // Save the user's message before processing it.
            chatHistoryService.saveMessage(activeConversationId, userId, "USER", text);

            String agentResponse;

            if (text.equalsIgnoreCase("confirm")) {
                // Execute the pending SQL operation after user confirmation.
                agentResponse = confirmSqlOperation(userId, activeSessionId);
            } else if (text.equalsIgnoreCase("cancel")) {
                // Cancel the pending SQL operation without executing it.
                agentResponse = confirmationService.cancel();
            } else {
                // Stores the final AI response
                StringBuilder response = new StringBuilder();

                // Sends the user's message to the AI agent and returns a stream of execution events
                runner.runAsync(userId, activeSessionId, Content.fromParts(Part.fromText(text)))
                        // Processes events one by one and waits until the stream completes
                        .blockingForEach(event -> {

                    if (event.finalResponse() && event.content().isPresent()) {
                        response.append(event.stringifyContent());
                    }
                });

                if (response.isEmpty()) {
                    response.append("No response. Please try again.");
                }

                agentResponse = response.toString();
            }

            chatHistoryService.saveMessage(activeConversationId, userId, "ASSISTANT", agentResponse);

            log.info("Chat response generated. Conversation ID: {}", activeConversationId);

            return new ChatResponse(activeConversationId, activeSessionId, agentResponse, confirmationService.isConfirmationPending());
        } catch (Exception exception) {
            log.error("Agent error. Conversation ID: {}", activeConversationId, exception);
            return new ChatResponse(
                    activeConversationId,
                    activeSessionId,
                    "Error: " + exception.getMessage(),
                    false
            );
        }
    }

    public String confirmSqlOperation(String userId, String sessionId) {

        if (sessionId == null || sessionId.isBlank()) {
            return "Invalid session. Please start a new chat.";
        }

        // Execute only the SQL operation confirmed by the user.

        // Do not trigger another agent run here.
        // Updated data will be fetched only when the user asks for it.

        return confirmationService.confirm();
    }
}
