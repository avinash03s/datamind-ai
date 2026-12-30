
package com.datamindAI.DatamindAI.repository;

import com.datamindAI.DatamindAI.entity.ChatAttachment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface ChatAttachmentRepository extends JpaRepository<ChatAttachment, UUID> {

    List<ChatAttachment> findByConversationIdOrderByCreatedAtAsc(UUID conversationId);

    List<ChatAttachment> findByConversationIdAndStatusOrderByCreatedAtAsc(UUID conversationId, String status);

    Optional<ChatAttachment> findByIdAndConversationId(UUID id, UUID conversationId);

    // Count references before deleting a shared file from PostgreSQL.
    long countByFileBlob_Id(UUID fileBlobId);
}
