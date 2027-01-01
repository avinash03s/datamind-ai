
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

import java.util.Locale;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
@RequiredArgsConstructor
public class DatabaseAgentService {

    private static final Logger log =
            LoggerFactory.getLogger(DatabaseAgentService.class);

    private static final String APP_NAME = "datamind_ai";

    // Detect export marker returned by FileExportTool.
    private static final Pattern EXPORT_PATTERN = Pattern.compile(
            "EXPORT_READY\\|exportId=([a-fA-F0-9-]{36})"
                    + "\\|fileName=([^|\\r\\n]+)"
                    + "\\|format=([^|\\r\\n]+)"
    );

    // Detect Markdown links containing export:UUID.
    private static final Pattern EXPORT_LINK_PATTERN = Pattern.compile(
            "\\[Download(?:\\s+([^\\]]+))?\\]\\(export:([a-fA-F0-9-]{36})\\)",
            Pattern.CASE_INSENSITIVE
    );

    // Detect invalid filename-only export links.
    private static final Pattern INVALID_EXPORT_LINK_PATTERN = Pattern.compile(
            "\\[Download[^\\]]*\\]\\([^)]*\\.(?:pdf|txt|csv|xlsx|sql)\\)",
            Pattern.CASE_INSENSITIVE
    );

    private final Runner runner;
    private final SqlConfirmationService confirmationService;
    private final ChatHistoryService chatHistoryService;

    public ChatResponse chat(
            String userId,
            String sessionId,
            UUID conversationId,
            String message) {

        if (message == null || message.isBlank()) {
            return new ChatResponse(
                    conversationId,
                    sessionId,
                    "Please enter a message.",
                    false
            );
        }

        String text = message.trim();

        UUID activeConversationId = conversationId;
        String activeSessionId = sessionId;

        String downloadUrl = null;
        String fileName = null;
        String fileFormat = null;

        try {

            // ==========================================
            // 1. CREATE OR RECOVER CONVERSATION
            // ==========================================

            if (activeConversationId == null) {

                activeSessionId = createAdkSession(userId);

                ChatConversation conversation =
                        chatHistoryService.createConversation(
                                userId,
                                text,
                                activeSessionId
                        );

                activeConversationId = conversation.getId();

                log.info(
                        "New chat started. Conversation ID: {}",
                        activeConversationId
                );

            } else {

                ChatConversation conversation =
                        chatHistoryService.getConversation(
                                activeConversationId,
                                userId
                        );

                activeSessionId = getOrCreateValidSession(
                        userId,
                        conversation.getAdkSessionId()
                );

                if (!activeSessionId.equals(
                        conversation.getAdkSessionId())) {

                    chatHistoryService.updateAdkSessionId(
                            activeConversationId,
                            userId,
                            activeSessionId
                    );
                }
            }

            // ==========================================
            // 2. SAVE USER MESSAGE
            // ==========================================

            chatHistoryService.saveMessage(
                    activeConversationId,
                    userId,
                    "USER",
                    text
            );

            // ==========================================
            // 3. PROCESS USER MESSAGE
            // ==========================================

            String agentResponse;

            // Holds export marker from any ADK event.
            AtomicReference<String> exportMarker =
                    new AtomicReference<>(null);

            if (text.equalsIgnoreCase("confirm")) {

                agentResponse =
                        confirmSqlOperation(userId, activeSessionId);

            } else if (text.equalsIgnoreCase("cancel")) {

                agentResponse = confirmationService.cancel();

            } else {

                StringBuilder response = new StringBuilder();

                runner.runAsync(
                                userId,
                                activeSessionId,
                                Content.fromParts(Part.fromText(text))
                        )
                        .blockingForEach(event -> {

                            if (event.content().isPresent()) {

                                String eventContent =
                                        event.stringifyContent();

                                // IMPORTANT:
                                // Inspect every event, not only finalResponse.
                                // FileExportTool may return EXPORT_READY
                                // in a tool execution event.

                                Matcher toolMatcher =
                                        EXPORT_PATTERN.matcher(eventContent);

                                if (toolMatcher.find()) {

                                    exportMarker.set(toolMatcher.group());

                                    log.info(
                                            "Export marker captured from ADK event."
                                    );
                                }

                                // Keep the normal final AI response.
                                if (event.finalResponse()) {

                                    response.append(eventContent);
                                }
                            }
                        });

                if (response.isEmpty()) {

                    response.append(
                            "No response. Please try again."
                    );
                }

                agentResponse = response.toString();
            }

            // ==========================================
            // 4. DETECT EXPORT METADATA
            // ==========================================

            // First check the captured tool marker.
            // If unavailable, check the final response.
            String markerToProcess = exportMarker.get();

            if (markerToProcess == null) {
                markerToProcess = agentResponse;
            }

            Matcher exportMatcher =
                    EXPORT_PATTERN.matcher(markerToProcess);

            if (exportMatcher.find()) {

                UUID exportId =
                        UUID.fromString(exportMatcher.group(1));

                fileName = exportMatcher.group(2).trim();

                fileFormat = exportMatcher.group(3)
                        .trim()
                        .toUpperCase(Locale.ROOT);

                downloadUrl =
                        "/api/export/download/" + exportId;

                // Do not show a fake Markdown URL.
                agentResponse =
                        "Your " + fileFormat
                                + " export file is ready: " + fileName;

                log.info(
                        "Export metadata detected. ID: {}, File: {}, Format: {}",
                        exportId,
                        fileName,
                        fileFormat
                );

            } else {

                // Fallback for Markdown export:UUID links.
                Matcher linkMatcher =
                        EXPORT_LINK_PATTERN.matcher(agentResponse);

                if (linkMatcher.find()) {

                    UUID exportId =
                            UUID.fromString(linkMatcher.group(2));

                    String linkLabel = linkMatcher.group(1);

                    fileName = linkLabel != null
                            ? linkLabel.trim()
                            : "Database Export";

                    fileFormat = detectExportFormat(
                            fileName,
                            agentResponse
                    );

                    downloadUrl =
                            "/api/export/download/" + exportId;

                    agentResponse =
                            "Your " + fileFormat
                                    + " export file is ready: " + fileName;

                    log.info(
                            "Markdown export link detected. Export ID: {}",
                            exportId
                    );

                } else {

                    // AI must not show a fake download link
                    // when the tool did not return an export ID.
                    Matcher invalidLinkMatcher =
                            INVALID_EXPORT_LINK_PATTERN.matcher(agentResponse);

                    if (invalidLinkMatcher.find()) {

                        agentResponse =
                                "The AI returned a download filename, "
                                        + "but the backend did not receive a valid "
                                        + "export ID. Please try generating the export again.";

                        log.warn(
                                "Export download link received without a valid export ID."
                        );
                    }
                }
            }

            // ==========================================
            // 5. SAVE ASSISTANT RESPONSE
            // ==========================================

            chatHistoryService.saveMessage(
                    activeConversationId,
                    userId,
                    "ASSISTANT",
                    agentResponse
            );

            log.info(
                    "Chat response generated. Conversation ID: {}",
                    activeConversationId
            );

            // ==========================================
            // 6. RETURN CHAT RESPONSE
            // ==========================================

            return new ChatResponse(
                    activeConversationId,
                    activeSessionId,
                    agentResponse,
                    confirmationService.isConfirmationPending(),
                    downloadUrl,
                    fileName,
                    fileFormat
            );

        } catch (Exception exception) {

            log.error(
                    "Agent error. Conversation ID: {}",
                    activeConversationId,
                    exception
            );

            return new ChatResponse(
                    activeConversationId,
                    activeSessionId,
                    "Error: " + exception.getMessage(),
                    false
            );
        }
    }

    // ==========================================
    // 7. DETECT EXPORT FORMAT
    // ==========================================

    private String detectExportFormat(
            String fileName,
            String response) {

        String value = (fileName + " " + response)
                .toUpperCase(Locale.ROOT);

        if (value.contains("XLSX")
                || value.contains("EXCEL")) {
            return "XLSX";
        }

        if (value.contains("CSV")) {
            return "CSV";
        }

        if (value.contains("SQL")) {
            return "SQL";
        }

        if (value.contains("TXT")
                || value.contains("TEXT")) {
            return "TXT";
        }

        if (value.contains("PDF")) {
            return "PDF";
        }

        return "PDF";
    }

    // ==========================================
    // 8. CHECK AND RECOVER ADK SESSION
    // ==========================================

    private String getOrCreateValidSession(
            String userId,
            String sessionId) {

        if (sessionId != null && !sessionId.isBlank()) {

            try {

                boolean sessionExists = runner.sessionService()
                        .getSession(
                                APP_NAME,
                                userId,
                                sessionId,
                                Optional.empty()
                        )
                        .map(session -> true)
                        .defaultIfEmpty(false)
                        .blockingGet();

                if (sessionExists) {
                    return sessionId;
                }

            } catch (Exception exception) {

                log.warn(
                        "Unable to retrieve ADK session {}. Creating replacement.",
                        sessionId,
                        exception
                );
            }
        }

        log.warn(
                "ADK session missing for user {}. Creating a new session.",
                userId
        );

        return createAdkSession(userId);
    }

    // ==========================================
    // 9. CREATE NEW ADK SESSION
    // ==========================================

    private String createAdkSession(String userId) {

        return runner.sessionService()
                .createSession(APP_NAME, userId)
                .blockingGet()
                .id();
    }

    // ==========================================
    // 10. CONFIRM PENDING SQL OPERATION
    // ==========================================

    public String confirmSqlOperation(
            String userId,
            String sessionId) {

        if (sessionId == null || sessionId.isBlank()) {

            return "Invalid session. Please start a new chat.";
        }

        return confirmationService.confirm();
    }
}
