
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
        name = "file_blobs",
        indexes = {
                @Index(name = "idx_file_blob_sha256", columnList = "sha256", unique = true)
        }
)
public class FileBlob {

    @Id
    @Column(nullable = false, updatable = false)
    private UUID id;

    // SHA-256 ensures identical binary files share one database record.
    @Column(name = "sha256", nullable = false, unique = true, length = 64)
    private String sha256;

    // PostgresSQL BYTEA stores the original uploaded file bytes.
    @Column(name = "file_data", nullable = false, columnDefinition = "BYTEA")
    private byte[] fileData;

    @Column(name = "mime_type", nullable = false, length = 150)
    private String mimeType;

    @Column(name = "size_bytes", nullable = false)
    private long sizeBytes;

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

        if (status == null) {
            status = "STORED";
        }
    }
}
