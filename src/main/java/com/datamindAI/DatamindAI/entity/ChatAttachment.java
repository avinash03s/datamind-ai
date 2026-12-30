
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
        name = "chat_attachments",
        indexes = {
                @Index(name = "idx_attachment_conversation", columnList = "conversation_id"),
                @Index(name = "idx_attachment_file_blob", columnList = "file_blob_id")
        }
)
public class ChatAttachment {

    @Id
    @Column(nullable = false, updatable = false)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "conversation_id", nullable = false)
    private ChatConversation conversation;

    // Each conversation keeps its own attachment name and reference.
    @Column(name = "original_filename", nullable = false, length = 255)
    private String originalFilename;

    // Kept for compatibility with the existing database schema.
    // Actual file bytes will now be stored through FileBlob.
    @Column(name = "storage_key", nullable = false, unique = true, length = 100)
    private String storageKey;

    @Column(name = "mime_type", nullable = false, length = 150)
    private String mimeType;

    @Column(name = "size_bytes", nullable = false)
    private long sizeBytes;

    @Column(name = "sha256", nullable = false, length = 64)
    private String sha256;

    // Multiple conversation attachments can reference the same stored file.
    // Nullable to keep existing attachment rows compatible.
    @ManyToOne(fetch = FetchType.LAZY, optional = true)
    @JoinColumn(name = "file_blob_id", nullable = true)
    private FileBlob fileBlob;

    @Column(nullable = false, length = 30)
    private String status;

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
