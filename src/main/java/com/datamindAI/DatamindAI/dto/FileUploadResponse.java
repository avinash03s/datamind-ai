package com.datamindAI.DatamindAI.dto;

import java.util.UUID;

public record FileUploadResponse(
        UUID attachmentId,
        UUID conversationId,
        String fileName,
        String mimeType,
        long sizeBytes,
        String status) {}