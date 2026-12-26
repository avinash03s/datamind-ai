package com.datamindAI.DatamindAI.repository;

import com.datamindAI.DatamindAI.entity.ChatConversation;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface ChatConversationRepository extends JpaRepository<ChatConversation, UUID> {

    List<ChatConversation> findTop15ByUserIdOrderByUpdatedAtDesc(String userId);

    Optional<ChatConversation> findByIdAndUserId(UUID id, String userId);

    Optional<ChatConversation> findByAdkSessionIdAndUserId(String adkSessionId, String userId);
}