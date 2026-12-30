
package com.datamindAI.DatamindAI.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;
import java.util.UUID;

@Getter
@Setter
@Entity
@Table(
        name = "attachment_chunks",
        indexes = {
                @Index(name = "idx_attachment_chunk_file_blob", columnList = "file_blob_id")
        }
)
public class AttachmentChunk {

    @Id
    @Column(nullable = false, updatable = false)
    private UUID id;

    // Chunks belong to shared file content, not an individual conversation.
    @Column(name = "file_blob_id")
    private UUID fileBlobId;

    @Column(name = "chunk_index", nullable = false)
    private int chunkIndex;

    @Column(name = "content", nullable = false, columnDefinition = "TEXT")
    private String content;

    @Column(name = "character_count", nullable = false)
    private int characterCount;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    @PrePersist
    public void onCreate() {
        if (id == null) {
            id = UUID.randomUUID();
        }

        if (createdAt == null) {
            createdAt = LocalDateTime.now();
        }
    }
}
