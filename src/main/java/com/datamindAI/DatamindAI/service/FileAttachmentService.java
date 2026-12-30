
package com.datamindAI.DatamindAI.service;

import com.datamindAI.DatamindAI.dto.ExtractedFileContent;
import com.datamindAI.DatamindAI.dto.FileUploadResponse;
import com.datamindAI.DatamindAI.entity.ChatAttachment;
import com.datamindAI.DatamindAI.entity.ChatConversation;
import com.datamindAI.DatamindAI.entity.FileBlob;
import com.datamindAI.DatamindAI.exception.FileProcessingException;
import com.datamindAI.DatamindAI.repository.ChatAttachmentRepository;
import com.datamindAI.DatamindAI.repository.FileBlobRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.multipart.MultipartFile;

import java.util.UUID;

@Service
@Slf4j
public class FileAttachmentService {

    private final FileValidationService validationService;
    private final FileStorageService storageService;
    private final ChatHistoryService chatHistoryService;
    private final ChatAttachmentRepository attachmentRepository;
    private final FileBlobRepository fileBlobRepository;
    private final FileExtractionService extractionService;
    private final AttachmentChunkService chunkService;
    private final TransactionTemplate transactionTemplate;

    public FileAttachmentService(FileValidationService validationService, FileStorageService storageService, ChatHistoryService chatHistoryService, ChatAttachmentRepository attachmentRepository, FileBlobRepository fileBlobRepository, FileExtractionService extractionService, AttachmentChunkService chunkService,
                                 @Qualifier("chatTransactionManager")
                                 PlatformTransactionManager transactionManager
    ) {
        this.validationService = validationService;
        this.storageService = storageService;
        this.chatHistoryService = chatHistoryService;
        this.attachmentRepository = attachmentRepository;
        this.fileBlobRepository = fileBlobRepository;
        this.extractionService = extractionService;
        this.chunkService = chunkService;

        this.transactionTemplate = new TransactionTemplate(transactionManager);
    }

    public synchronized FileUploadResponse upload(String userId, UUID conversationId, String sessionId, MultipartFile file) {

        if (userId == null || userId.isBlank()) {
            throw new FileProcessingException("Invalid user.");
        }

        if (conversationId == null) {
            throw new FileProcessingException("Conversation ID is required.");
        }

        if (sessionId == null || sessionId.isBlank()) {
            throw new FileProcessingException("Session ID is required.");
        }

        // Validate the file before storing any bytes.
        FileValidationService.ValidatedFile validatedFile = validationService.validate(file);

        AttachmentRegistration registration;

        try {
            // Save the file blob and its conversation reference in one transaction.
            registration = transactionTemplate.execute(status -> {

                ChatConversation conversation = chatHistoryService.getConversation(conversationId, userId);

                if (!sessionId.equals(conversation.getAdkSessionId())) {
                    throw new FileProcessingException("Session does not belong to this conversation.");
                }

                FileStorageService.StoredFile storedFile = storageService.store(file);

                FileBlob fileBlob = fileBlobRepository.findById(storedFile.fileBlobId())
                        .orElseThrow(() -> new FileProcessingException("Stored file information was not found."));

                ChatAttachment attachment = new ChatAttachment();

                attachment.setConversation(conversation);
                attachment.setOriginalFilename(validatedFile.originalFilename());

                // Keep the legacy unique column compatible with the database.
                attachment.setStorageKey("db-" + UUID.randomUUID());

                attachment.setMimeType(validatedFile.mimeType());
                attachment.setSizeBytes(storedFile.sizeBytes());
                attachment.setSha256(storedFile.sha256());
                attachment.setFileBlob(fileBlob);
                attachment.setStatus(fileBlob.getStatus());

                ChatAttachment savedAttachment = attachmentRepository.saveAndFlush(attachment);

                log.info("Attachment registered. Attachment ID: {}, File Blob ID: {}, Conversation ID: {}", savedAttachment.getId(),
                        fileBlob.getId(), conversationId);

                return new AttachmentRegistration(createResponse(savedAttachment, conversationId), fileBlob.getId());
            });

        } catch (RuntimeException exception) {

            log.error("Attachment registration failed. Conversation ID: {}", conversationId, exception);

            if (exception instanceof FileProcessingException fileException) {
                throw fileException;
            }

            throw new FileProcessingException("Unable to register the uploaded file.", exception);
        }

        // Process the shared file only when its content is not already READY.
        return processUploadedAttachment(userId, conversationId, registration);
    }

    /**
     * Deletes the conversation reference first.
     * Shared binary and chunks are removed only when no references remain.
     */
    public void deleteAttachment(String userId, UUID conversationId, UUID attachmentId) {

        if (userId == null || userId.isBlank() || conversationId == null || attachmentId == null) {

            throw new FileProcessingException("Invalid attachment information.");
        }

        try {
            transactionTemplate.executeWithoutResult(status -> {

                // Verify that the conversation belongs to this user.
                chatHistoryService.getConversation(conversationId, userId);

                ChatAttachment attachment = attachmentRepository
                        .findByIdAndConversationId(attachmentId, conversationId)
                        .orElseThrow(() -> new FileProcessingException("Attachment does not belong to this conversation."));

                UUID fileBlobId = null;

                if (attachment.getFileBlob() != null) {
                    fileBlobId = attachment.getFileBlob().getId();
                }
                // Remove only this conversation's attachment reference.
                attachmentRepository.delete(attachment);
                attachmentRepository.flush();

                if (fileBlobId != null) {

                    long remainingReferences = attachmentRepository.countByFileBlob_Id(fileBlobId);

                    // Delete shared content only after its last reference is removed.
                    if (remainingReferences == 0) {
                        chunkService.deleteChunks(fileBlobId);
                        storageService.delete(fileBlobId);

                        log.info("Unused file blob and chunks deleted: {}", fileBlobId);
                    } else {
                        log.info("Shared file retained. Blob ID: {}, Remaining references: {}", fileBlobId, remainingReferences);
                    }
                }

                log.info("Attachment metadata deleted. Attachment ID: {}", attachmentId);
            });

        } catch (RuntimeException exception) {

            log.error("Attachment deletion failed. Attachment ID: {}", attachmentId, exception);

            if (exception instanceof FileProcessingException fileException) {
                throw fileException;
            }

            throw new FileProcessingException("Unable to delete the attachment.", exception);
        }

        log.info("Attachment completely removed. Attachment ID: {}", attachmentId);
    }

    private FileUploadResponse processUploadedAttachment(String userId, UUID conversationId, AttachmentRegistration registration) {

        UUID attachmentId = registration.response().attachmentId();
        UUID fileBlobId = registration.fileBlobId();

        FileBlob fileBlob = fileBlobRepository.findById(fileBlobId)
                .orElseThrow(() -> new FileProcessingException("Stored file information was not found."));

        // Reuse an already processed file without extracting it again.
        if ("READY".equalsIgnoreCase(fileBlob.getStatus())) {

            updateAttachmentStatus(attachmentId, conversationId, "READY");
            return getCurrentResponse(attachmentId, conversationId);
        }

        // Images are handled separately by the multimodal image service.
        if (registration.response().mimeType().startsWith("image/")) {

            updateBlobStatus(fileBlobId, "READY");

            updateAttachmentStatus(attachmentId, conversationId, "READY");

            log.info("Image attachment is ready for multimodal processing. Attachment ID: {}", attachmentId);

            return getCurrentResponse(attachmentId, conversationId);
        }

        try {
            updateBlobStatus(fileBlobId, "PROCESSING");

            updateAttachmentStatus(attachmentId, conversationId, "PROCESSING");

            // Extract readable text from the PostgreSQL-stored document.
            ExtractedFileContent extractedContent = extractionService.extract(userId, conversationId, attachmentId);

            // Save extracted chunks against the shared file ID.
            chunkService.saveChunks(fileBlobId, extractedContent);

            updateBlobStatus(fileBlobId, "READY");

            updateAttachmentStatus(attachmentId, conversationId, "READY");

            log.info("Document processing completed. Attachment ID: {}, File Blob ID: {}", attachmentId, fileBlobId);

        } catch (RuntimeException exception) {

            updateBlobStatus(fileBlobId, "FAILED");

            updateAttachmentStatus(attachmentId, conversationId, "FAILED");

            log.error("Document processing failed. Attachment ID: {}", attachmentId, exception);
        }

        return getCurrentResponse(attachmentId, conversationId);
    }

    private void updateBlobStatus(UUID fileBlobId, String newStatus) {

        transactionTemplate.executeWithoutResult(status -> {

            FileBlob fileBlob = fileBlobRepository.findById(fileBlobId)
                    .orElseThrow(() -> new FileProcessingException("Stored file information was not found."));

            fileBlob.setStatus(newStatus);
            fileBlobRepository.save(fileBlob);
        });
    }

    private void updateAttachmentStatus(UUID attachmentId, UUID conversationId, String newStatus) {

        transactionTemplate.executeWithoutResult(status -> {

            ChatAttachment attachment = attachmentRepository
                    .findByIdAndConversationId(attachmentId, conversationId)
                    .orElseThrow(() -> new FileProcessingException("Attachment does not belong to this conversation."));

            attachment.setStatus(newStatus);
            attachmentRepository.save(attachment);
        });
    }

    private FileUploadResponse getCurrentResponse(UUID attachmentId, UUID conversationId) {

        ChatAttachment attachment = attachmentRepository
                .findByIdAndConversationId(attachmentId, conversationId)
                .orElseThrow(() -> new FileProcessingException("Uploaded attachment was not found."));

        return createResponse(attachment, conversationId);
    }

    private FileUploadResponse createResponse(ChatAttachment attachment, UUID conversationId) {

        return new FileUploadResponse(
                attachment.getId(),
                conversationId,
                attachment.getOriginalFilename(),
                attachment.getMimeType(),
                attachment.getSizeBytes(),
                attachment.getStatus()
        );
    }

    private record AttachmentRegistration(
            FileUploadResponse response,
            UUID fileBlobId) {
    }
}
