
package com.datamindAI.DatamindAI.service;

import com.datamindAI.DatamindAI.entity.FileBlob;
import com.datamindAI.DatamindAI.repository.FileBlobRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class FileStorageService {

    private final FileBlobRepository fileBlobRepository;

    /**
     * Stores a new file in PostgreSQL or reuses an identical existing file.
     * Synchronized to avoid duplicate inserts from simultaneous uploads in this application instance.
     */
    @Transactional(transactionManager = "chatTransactionManager")
    public synchronized StoredFile store(MultipartFile file) {

        try {
            byte[] fileBytes = file.getBytes();
            String sha256 = calculateSha256(fileBytes);

            // Reuse the existing binary when its content hash matches.
            var existingBlob = fileBlobRepository.findBySha256(sha256);

            if (existingBlob.isPresent()) {
                FileBlob blob = existingBlob.get();
                log.info("Reusing existing file blob: {}", blob.getId());
                return new StoredFile(blob.getId(), blob.getSizeBytes(), blob.getSha256(), false);
            }

            FileBlob blob = new FileBlob();
            blob.setSha256(sha256);
            blob.setFileData(fileBytes);
            blob.setMimeType(file.getContentType());
            blob.setSizeBytes(fileBytes.length);
            blob.setStatus("STORED");

            FileBlob savedBlob = fileBlobRepository.save(blob);

            log.info("Stored new file blob in PostgreSQL: {}", savedBlob.getId());

            return new StoredFile(savedBlob.getId(), savedBlob.getSizeBytes(), savedBlob.getSha256(), true);

        } catch (IOException exception) {
            throw new IllegalStateException("Unable to read uploaded file.", exception);
        }
    }

    @Transactional(transactionManager = "chatTransactionManager", readOnly = true)
    public byte[] readBytes(UUID fileBlobId, long maxBytes) {

        FileBlob blob = fileBlobRepository.findById(fileBlobId).orElseThrow(() -> new IllegalArgumentException("Uploaded file was not found."));

        byte[] fileBytes = blob.getFileData();

        if (fileBytes == null || fileBytes.length == 0) {
            throw new IllegalStateException("Stored file content is empty.");
        }

        if (fileBytes.length > maxBytes) {
            throw new IllegalArgumentException("Stored file exceeds the allowed size.");
        }

        return fileBytes;
    }

    @Transactional(transactionManager = "chatTransactionManager")
    public void delete(UUID fileBlobId) {

        if (fileBlobId == null) {
            return;
        }

        fileBlobRepository.deleteById(fileBlobId);

        log.info("Deleted file blob from PostgreSQL: {}", fileBlobId);
    }

    private String calculateSha256(byte[] fileBytes) {

        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(fileBytes);

            return HexFormat.of().formatHex(hash);

        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 algorithm is not available.", exception);
        }
    }

    public record StoredFile(UUID fileBlobId, long sizeBytes, String sha256, boolean newlyCreated) {
    }
}
