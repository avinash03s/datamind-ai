
package com.datamindAI.DatamindAI.repository;

import com.datamindAI.DatamindAI.entity.ChatConversation;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface ChatConversationRepository extends JpaRepository<ChatConversation, UUID> {

    // Return only conversations that contain at least one actual chat message.
    @Query("""
            SELECT c
            FROM ChatConversation c
            WHERE c.userId = :userId
            AND EXISTS (
                SELECT m.id
                FROM ChatMessage m
                WHERE m.conversation = c
            )
            ORDER BY c.updatedAt DESC
            """)
    List<ChatConversation> findRecentConversationsWithMessages(
            @Param("userId") String userId,
            Pageable pageable
    );

    Optional<ChatConversation> findByIdAndUserId(UUID id, String userId);

    Optional<ChatConversation> findByAdkSessionIdAndUserId(String adkSessionId, String userId);
}
