
package com.datamindAI.DatamindAI.service;

import com.datamindAI.DatamindAI.entity.ChatConversation;
import com.datamindAI.DatamindAI.entity.ChatMessage;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ChatHistoryService {

    ChatConversation createConversation(
            String userId,
            String firstMessage,
            String adkSessionId
    );

    ChatMessage saveMessage(
            UUID conversationId,
            String userId,
            String role,
            String content
    );

    List<ChatConversation> getRecentConversations(String userId);

    List<ChatMessage> getConversationMessages(
            UUID conversationId,
            String userId
    );

    ChatConversation getConversation(
            UUID conversationId,
            String userId
    );

    ChatConversation getConversationBySessionId(
            String sessionId,
            String userId
    );

    Optional<ChatConversation> findConversationBySessionId(
            String sessionId,
            String userId
    );

    // Update ADK session ID for an existing conversation
    ChatConversation updateAdkSessionId(
            UUID conversationId,
            String userId,
            String newSessionId
    );
}
