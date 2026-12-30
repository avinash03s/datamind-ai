
package com.datamindAI.DatamindAI.repository;

import com.datamindAI.DatamindAI.entity.AttachmentChunk;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface AttachmentChunkRepository
        extends JpaRepository<AttachmentChunk, UUID> {

    List<AttachmentChunk> findByFileBlobIdOrderByChunkIndexAsc(UUID fileBlobId);

    void deleteByFileBlobId(UUID fileBlobId);
}
