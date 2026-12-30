
package com.datamindAI.DatamindAI.service;

import com.datamindAI.DatamindAI.exception.FileProcessingException;
import org.apache.tika.Tika;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

@Service
public class FileValidationService {

    private static final Logger log = LoggerFactory.getLogger(FileValidationService.class);

    private static final Tika TIKA = new Tika();

    @Value("${datamind.files.max-image-size-bytes:10485760}")
    private long maxImageSizeBytes;

    private static final Map<String, Set<String>> ALLOWED_TYPES = Map.ofEntries(
            Map.entry("pdf", Set.of("application/pdf")),

            Map.entry("doc", Set.of("application/msword")),
            Map.entry("docx", Set.of("application/vnd.openxmlformats-officedocument.wordprocessingml.document")),

            Map.entry("xls", Set.of("application/vnd.ms-excel")),
            Map.entry("xlsx", Set.of("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet")),

            Map.entry("ppt", Set.of("application/vnd.ms-powerpoint")),
            Map.entry("pptx", Set.of("application/vnd.openxmlformats-officedocument.presentationml.presentation")),

            Map.entry("png", Set.of("image/png")),
            Map.entry("jpg", Set.of("image/jpeg")),
            Map.entry("jpeg", Set.of("image/jpeg")),
            Map.entry("webp", Set.of("image/webp")),

            Map.entry("txt", Set.of("text/plain")),
            Map.entry("csv", Set.of("text/plain", "text/csv", "application/csv")),
            Map.entry("sql", Set.of("text/plain", "application/sql", "text/x-sql")),
            Map.entry("json", Set.of("application/json", "text/plain")),
            Map.entry("xml", Set.of("application/xml", "text/xml", "text/plain"))
    );

    @Value("${datamind.files.max-size-bytes:26214400}")
    private long maxFileSize;

    public ValidatedFile validate(MultipartFile file) {

        if (file == null || file.isEmpty()) {
            throw new FileProcessingException("Please select a non-empty file.");
        }

        if (file.getSize() > maxFileSize) {
            throw new FileProcessingException("File size exceeds the allowed limit of 25 MB.");
        }

        String originalFilename = sanitizeFilename(file.getOriginalFilename());

        int dotIndex = originalFilename.lastIndexOf('.');
        if (dotIndex <= 0 || dotIndex == originalFilename.length() - 1) {
            throw new FileProcessingException("File extension is missing.");
        }

        String extension = originalFilename.substring(dotIndex + 1).toLowerCase(Locale.ROOT);

        Set<String> allowedMimeTypes = ALLOWED_TYPES.get(extension);

        if (allowedMimeTypes == null) {
            throw new FileProcessingException("Unsupported file type: ." + extension);
        }

        String detectedMimeType;

        try (InputStream inputStream = file.getInputStream()) {
            detectedMimeType = TIKA.detect(inputStream, originalFilename);
        } catch (IOException exception) {
            log.warn("Unable to inspect uploaded file: {}", originalFilename);
            throw new FileProcessingException("Unable to read the uploaded file.", exception);
        }

        if (!allowedMimeTypes.contains(detectedMimeType)) {
            log.warn("File type validation failed. Extension: {}, detected MIME: {}", extension, detectedMimeType);
            throw new FileProcessingException("File content does not match its file extension.");
        }

        // Apply a separate 10 MB limit to uploaded images.
        if (detectedMimeType.startsWith("image/") && file.getSize() > maxImageSizeBytes) {

            throw new FileProcessingException("Image size exceeds the allowed 10 MB limit.");
        }

        log.info("File validation successful. Name: {}, Size: {} bytes, Type: {}", originalFilename, file.getSize(), detectedMimeType);

        return new ValidatedFile(originalFilename, extension, detectedMimeType, file.getSize());
    }

    private String sanitizeFilename(String filename) {

        if (filename == null || filename.isBlank()) {
            throw new FileProcessingException("File name is missing.");
        }

        // Remove any client-supplied directory information.
        String safeName = filename.replace('\\', '/');
        safeName = safeName.substring(safeName.lastIndexOf('/') + 1);

        if (safeName.isBlank() || safeName.length() > 255) {
            throw new FileProcessingException("Invalid file name.");
        }

        if (safeName.chars().anyMatch(Character::isISOControl)) {
            throw new FileProcessingException("File name contains invalid characters.");
        }

        return safeName;
    }

    public record ValidatedFile(String originalFilename, String extension, String mimeType, long sizeBytes) {
    }
}
