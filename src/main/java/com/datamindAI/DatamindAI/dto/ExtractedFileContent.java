
package com.datamindAI.DatamindAI.dto;

import java.util.UUID;

public record ExtractedFileContent(
        UUID fileBlobId,
        String fileName,
        String mimeType,
        String title,
        String extractedText,
        int characterCount
) {
}
