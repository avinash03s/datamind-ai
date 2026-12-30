
package com.datamindAI.DatamindAI.repository;

import com.datamindAI.DatamindAI.entity.FileBlob;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface FileBlobRepository extends JpaRepository<FileBlob, UUID> {

    // Reuse an existing database file when the uploaded content is identical.
    Optional<FileBlob> findBySha256(String sha256);
}
