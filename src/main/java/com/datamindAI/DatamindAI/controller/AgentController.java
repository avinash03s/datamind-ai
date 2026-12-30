package com.datamindAI.DatamindAI.controller;

import com.datamindAI.DatamindAI.dto.ChatRequest;
import com.datamindAI.DatamindAI.dto.ChatResponse;
import com.datamindAI.DatamindAI.dto.ConversationInitResponse;
import com.datamindAI.DatamindAI.service.DatabaseAgentService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/agent")
@RequiredArgsConstructor
public class AgentController {

    private final DatabaseAgentService databaseAgentService;

    // Creates a conversation and ADK session before file upload.
    @PostMapping("/conversation")
    public ResponseEntity<ConversationInitResponse> startConversation() {
        ConversationInitResponse response = databaseAgentService.startConversation("user");
        return ResponseEntity.ok(response);
    }

    @PostMapping("/chat")
    public ResponseEntity<ChatResponse> chat(@Valid @RequestBody ChatRequest request) {

        ChatResponse response = databaseAgentService.chat(
                "user",
                request.sessionId(),
                request.conversationId(),
                request.message(),
                request.attachmentIds());
        return ResponseEntity.ok(response);
    }
}