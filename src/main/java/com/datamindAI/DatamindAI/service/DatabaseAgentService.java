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
            /// Create a new conversation or load an existing one.
            if (activeConversationId == null) {

                activeSessionId = runner.sessionService().createSession(APP_NAME, userId).blockingGet().id();
                ChatConversation conversation = chatHistoryService.createConversation(userId, text, activeSessionId);
                activeConversationId = conversation.getId();

                log.info("New chat started. Conversation ID: {}", activeConversationId);

            } else {

                ChatConversation conversation = chatHistoryService.getConversation(activeConversationId, userId);
                activeSessionId = conversation.getAdkSessionId();
            }

            /// Save the user message.
            chatHistoryService.saveMessage(activeConversationId, userId, "USER", text);
            String agentResponse;

            /// Handle SQL confirmation.
            if (text.equalsIgnoreCase("confirm")) {
                agentResponse = confirmationService.confirm();
            } else if (text.equalsIgnoreCase("cancel")) {
                agentResponse = confirmationService.cancel();
            } else {
                confirmationService.clearPendingQuery();
                StringBuilder response = new StringBuilder();
                runner.runAsync(
                        userId,
                        activeSessionId,
                        Content.fromParts(Part.fromText(text))
                ).blockingForEach(event -> {

                    if (event.finalResponse() && event.content().isPresent()) {
                        response.append(event.stringifyContent());
                    }
                });
                if (response.isEmpty()) {
                    response.append("No response. Please try again.");
                }
                agentResponse = response.toString();
            }

            /// Save the agent response.
            chatHistoryService.saveMessage(activeConversationId, userId, "ASSISTANT", agentResponse);

            log.info("Chat response generated. Conversation ID: {}", activeConversationId);

            return new ChatResponse(activeConversationId, activeSessionId, agentResponse, confirmationService.isConfirmationPending());
        } catch (Exception exception) {

            log.error("Agent error. Conversation ID: {}",
                    activeConversationId, exception);

            return new ChatResponse(
                    activeConversationId,
                    activeSessionId,
                    "Error: " + exception.getMessage(),
                    false
            );
        }
    }
}