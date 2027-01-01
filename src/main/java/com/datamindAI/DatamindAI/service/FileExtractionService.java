
package com.datamindAI.DatamindAI.service;

import com.datamindAI.DatamindAI.dto.ExtractedFileContent;
import com.datamindAI.DatamindAI.entity.ChatAttachment;
import com.datamindAI.DatamindAI.exception.FileProcessingException;
import com.datamindAI.DatamindAI.repository.ChatAttachmentRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.tika.exception.TikaException;
import org.apache.tika.exception.WriteLimitReachedException;
import org.apache.tika.io.TikaInputStream;
import org.apache.tika.metadata.Metadata;
import org.apache.tika.metadata.TikaCoreProperties;
import org.apache.tika.parser.AutoDetectParser;
import org.apache.tika.parser.ParseContext;
import org.apache.tika.sax.BodyContentHandler;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.xml.sax.SAXException;

import java.io.IOException;
import java.util.Set;
import java.util.UUID;

@Service
@Slf4j
@RequiredArgsConstructor
public class FileExtractionService {

    private static final Set<String> SUPPORTED_EXTENSIONS = Set.of(
            "pdf",
            "doc",
            "docx",
            "xls",
            "xlsx",
            "ppt",
            "pptx",
            "txt",
            "csv",
            "sql",
            "json",
            "xml"
    );

    private final ChatAttachmentRepository attachmentRepository;
    private final ChatHistoryService chatHistoryService;
    private final FileStorageService storageService;

    @Value("${datamind.files.max-extracted-characters:5000000}")
    private int maxExtractedCharacters;

    public ExtractedFileContent extract(String userId, UUID conversationId, UUID attachmentId) {

        if (userId == null || userId.isBlank()
                || conversationId == null
                || attachmentId == null) {

            throw new FileProcessingException("Invalid conversation or attachment information.");
        }

        if (maxExtractedCharacters <= 0) {
            throw new FileProcessingException("Invalid document extraction configuration.");
        }

        // Verify that this conversation belongs to the requested user.
        chatHistoryService.getConversation(conversationId, userId);

        ChatAttachment attachment = attachmentRepository
                .findByIdAndConversationId(attachmentId, conversationId)
                .orElseThrow(() -> new FileProcessingException("Attachment does not belong to this conversation."));

        String extension = getExtension(attachment.getOriginalFilename());

        if (!SUPPORTED_EXTENSIONS.contains(extension)) {
            throw new FileProcessingException("This file type does not support text extraction.");
        }

        if ("FAILED".equalsIgnoreCase(attachment.getStatus())) {
            throw new FileProcessingException("This attachment is marked as failed.");
        }

        if (attachment.getFileBlob() == null) {
            throw new FileProcessingException("Stored file information is not available.");
        }

        // Read original file bytes directly from PostgreSQL.
        byte[] fileBytes = storageService.readBytes(attachment.getFileBlob().getId(), attachment.getSizeBytes());

        log.info("Starting document extraction. Attachment ID: {}, Type: {}", attachmentId, attachment.getMimeType());

        try {
            AutoDetectParser parser = new AutoDetectParser();

            // Tika stops parsing when the configured character limit is reached.
            BodyContentHandler handler = new BodyContentHandler(maxExtractedCharacters);

            Metadata metadata = new Metadata();

            // Keep the original file name for format detection.
            metadata.set(TikaCoreProperties.RESOURCE_NAME_KEY, attachment.getOriginalFilename());

            ParseContext context = new ParseContext();

            // Read file bytes stored in PostgresSQL using Tika.
            try (TikaInputStream inputStream = TikaInputStream.get(fileBytes, metadata)) {
                parser.parse(inputStream, handler, metadata, context);
            }

            String extractedText = handler.toString().trim();

            if (extractedText.isBlank()) {
                throw new FileProcessingException("No readable text found. The document may be scanned or empty.");
            }

            String title = metadata.get(TikaCoreProperties.TITLE);

            log.info("Document extraction completed. Attachment ID: {}, Characters: {}", attachmentId, extractedText.length());

            return new ExtractedFileContent(attachment.getFileBlob().getId(), attachment.getOriginalFilename(), attachment.getMimeType(), title, extractedText, extractedText.length());

        } catch (SAXException exception) {

            if (WriteLimitReachedException.isWriteLimitReached(exception)) {
                log.warn("Document extraction limit reached. Attachment ID: {}", attachmentId);

                throw new FileProcessingException("Extracted document content exceeds the allowed limit. " + "Please split the document into smaller files.");
            }

            log.error("Document parsing failed. Attachment ID: {}", attachmentId, exception);

            throw new FileProcessingException("Unable to extract readable content from this document.", exception);

        } catch (IOException | TikaException exception) {

            log.error("Document extraction failed. Attachment ID: {}", attachmentId, exception);

            throw new FileProcessingException("Unable to process the uploaded document.", exception);
        }
    }

    private String getExtension(String filename) {

        if (filename == null || filename.isBlank()) {
            throw new FileProcessingException("Invalid attachment file name.");
        }

        int dotIndex = filename.lastIndexOf('.');

        if (dotIndex <= 0 || dotIndex == filename.length() - 1) {
            throw new FileProcessingException("File extension is missing.");
        }

        return filename.substring(dotIndex + 1).toLowerCase();
    }
}
