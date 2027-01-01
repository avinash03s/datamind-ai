
package com.datamindAI.DatamindAI.service;

import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class ExportFileStorageService {

    private static final long EXPIRY_SECONDS = 3600;

    private final ConcurrentHashMap<UUID, StoredExport> exports =
            new ConcurrentHashMap<>();

    // Store export with an authenticated user ID.
    public UUID store(
            String userId,
            String fileName,
            String format,
            byte[] fileData) {

        if (userId == null || userId.isBlank()) {
            throw new IllegalArgumentException("User ID is required.");
        }

        if (fileName == null || fileName.isBlank()) {
            throw new IllegalArgumentException("File name is required.");
        }

        if (fileData == null || fileData.length == 0) {
            throw new IllegalArgumentException("Export file is empty.");
        }

        UUID exportId = UUID.randomUUID();

        StoredExport storedExport = new StoredExport(
                userId,
                fileName,
                format,
                fileData,
                Instant.now().plusSeconds(EXPIRY_SECONDS)
        );

        exports.put(exportId, storedExport);

        return exportId;
    }

    // Temporary overload for the current ADK integration.
    // Replace with authenticated user ID integration before production.
    public UUID store(
            String fileName,
            String format,
            byte[] fileData) {

        return store(
                "system",
                fileName,
                format,
                fileData
        );
    }

    public StoredExport get(UUID exportId, String userId) {

        StoredExport file = exports.get(exportId);

        if (file == null) {
            throw new IllegalArgumentException(
                    "Export file not found or expired.");
        }

        if (Instant.now().isAfter(file.expiresAt())) {
            exports.remove(exportId);
            throw new IllegalArgumentException(
                    "Export file has expired.");
        }

        if (!file.userId().equals(userId)) {
            throw new SecurityException(
                    "You are not authorized to download this file.");
        }

        return file;
    }

    public record StoredExport(
            String userId,
            String fileName,
            String format,
            byte[] data,
            Instant expiresAt
    ) {
    }
}
