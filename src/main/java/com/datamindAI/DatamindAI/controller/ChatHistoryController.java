package com.datamindAI.DatamindAI.controller;

import com.datamindAI.DatamindAI.entity.ChatConversation;
import com.datamindAI.DatamindAI.entity.ChatMessage;
import com.datamindAI.DatamindAI.service.ChatHistoryService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/chat-history")
@RequiredArgsConstructor
public class ChatHistoryController {

    private final ChatHistoryService chatHistoryService;

    /**
     * Fetches the 15 most recently updated conversations for the current user.
     * Used to display chat history in the frontend sidebar.
     */
    @GetMapping
    public ResponseEntity<List<ChatConversation>> getRecentChats() {
        return ResponseEntity.ok(chatHistoryService.getRecentConversations("user"));
    }

    /**
     * Fetches all messages of a selected conversation. Used to display the complete chat when a user
     * opens a conversation from the sidebar.
     *
     * @param conversationId Unique ID of the selected conversation.
     */
    @GetMapping("/{conversationId}/messages")
    public ResponseEntity<List<ChatMessage>> getMessages(@PathVariable UUID conversationId) {
        return ResponseEntity.ok(chatHistoryService.getConversationMessages(conversationId, "user"));
    }

    /**
     * Deletes a conversation and its messages.
     *
     * @param conversationId Unique ID of the conversation to delete.
     */
    @DeleteMapping("/{conversationId}")
    public ResponseEntity<Void> deleteConversation(@PathVariable UUID conversationId) {
        chatHistoryService.deleteConversation(conversationId, "user");
        return ResponseEntity.noContent().build();
    }
}