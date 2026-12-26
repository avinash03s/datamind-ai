package com.datamindAI.DatamindAI.controller;

import com.datamindAI.DatamindAI.dto.ChatRequest;
import com.datamindAI.DatamindAI.dto.ChatResponse;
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

    @PostMapping("/chat")
    public ResponseEntity<ChatResponse> chat(@Valid @RequestBody ChatRequest request) {
        ChatResponse response = databaseAgentService.chat("user", request.sessionId(), request.conversationId(), request.message());
        return ResponseEntity.ok(response);
    }
}