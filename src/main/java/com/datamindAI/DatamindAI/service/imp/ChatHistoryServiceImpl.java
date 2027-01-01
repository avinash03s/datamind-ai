
package com.datamindAI.DatamindAI.service.imp;

import com.datamindAI.DatamindAI.entity.ChatConversation;
import com.datamindAI.DatamindAI.entity.ChatMessage;
import com.datamindAI.DatamindAI.repository.ChatConversationRepository;
import com.datamindAI.DatamindAI.repository.ChatMessageRepository;
import com.datamindAI.DatamindAI.service.ChatHistoryService;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Transactional(transactionManager = "chatTransactionManager")
public class ChatHistoryServiceImpl implements ChatHistoryService {

    private static final Logger log =
            LoggerFactory.getLogger(ChatHistoryServiceImpl.class);

    private static final int MAX_TITLE_LENGTH = 200;

    private final ChatConversationRepository conversationRepository;
    private final ChatMessageRepository messageRepository;

    @Override
    public ChatConversation createConversation(
            String userId,
            String firstMessage,
            String adkSessionId) {

        String title = generateTitle(firstMessage);

        ChatConversation conversation = new ChatConversation();
        conversation.setUserId(userId);
        conversation.setTitle(title);
        conversation.setAdkSessionId(adkSessionId);

        ChatConversation savedConversation =
                conversationRepository.save(conversation);

        log.info(
                "New conversation created. ID: {}",
                savedConversation.getId()
        );

        return savedConversation;
    }

    // Update ADK session ID for an existing conversation.
    @Override
    public ChatConversation updateAdkSessionId(
            UUID conversationId,
            String userId,
            String newSessionId) {

        if (newSessionId == null || newSessionId.isBlank()) {
            throw new IllegalArgumentException(
                    "Invalid ADK session ID."
            );
        }

        ChatConversation conversation =
                getConversationOrThrow(conversationId, userId);

        conversation.setAdkSessionId(newSessionId);
        conversation.setUpdatedAt(LocalDateTime.now());

        ChatConversation updatedConversation =
                conversationRepository.save(conversation);

        log.info(
                "ADK session updated. Conversation ID: {}, New Session ID: {}",
                conversationId,
                newSessionId
        );

        return updatedConversation;
    }

    @Override
    public ChatMessage saveMessage(
            UUID conversationId,
            String userId,
            String role,
            String content) {

        if (!"USER".equals(role) && !"ASSISTANT".equals(role)) {
            throw new IllegalArgumentException("Invalid message role.");
        }

        ChatConversation conversation =
                getConversationOrThrow(conversationId, userId);

        ChatMessage message = new ChatMessage();
        message.setConversation(conversation);
        message.setRole(role);
        message.setContent(content);

        ChatMessage savedMessage = messageRepository.save(message);

        conversation.setUpdatedAt(LocalDateTime.now());

        log.info(
                "Message saved. Conversation ID: {}, Role: {}",
                conversationId,
                role
        );

        return savedMessage;
    }

    @Override
    @Transactional
    public List<ChatConversation> getRecentConversations(String userId) {

        return conversationRepository
                .findTop15ByUserIdOrderByUpdatedAtDesc(userId);
    }

    @Override
    @Transactional
    public List<ChatMessage> getConversationMessages(
            UUID conversationId,
            String userId) {

        getConversationOrThrow(conversationId, userId);

        return messageRepository
                .findByConversationIdOrderByCreatedAtAsc(conversationId);
    }

    @Override
    @Transactional
    public ChatConversation getConversation(
            UUID conversationId,
            String userId) {

        return getConversationOrThrow(conversationId, userId);
    }

    @Override
    @Transactional
    public ChatConversation getConversationBySessionId(
            String sessionId,
            String userId) {

        return conversationRepository
                .findByAdkSessionIdAndUserId(sessionId, userId)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Conversation not found."
                        )
                );
    }

    @Override
    @Transactional
    public Optional<ChatConversation> findConversationBySessionId(
            String sessionId,
            String userId) {

        return conversationRepository
                .findByAdkSessionIdAndUserId(sessionId, userId);
    }

    private ChatConversation getConversationOrThrow(
            UUID conversationId,
            String userId) {

        return conversationRepository
                .findByIdAndUserId(conversationId, userId)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Conversation not found."
                        )
                );
    }

    private String generateTitle(String message) {

        String title = message.trim();

        if (title.length() > MAX_TITLE_LENGTH) {
            title = title.substring(0, MAX_TITLE_LENGTH);
        }

        return title;
    }
}
