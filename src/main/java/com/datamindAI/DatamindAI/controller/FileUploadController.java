package com.datamindAI.DatamindAI.controller;

import com.datamindAI.DatamindAI.dto.FileUploadResponse;
import com.datamindAI.DatamindAI.service.FileAttachmentService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.UUID;

@RestController
@RequestMapping("/api/agent/files")
@RequiredArgsConstructor
public class FileUploadController {

    private final FileAttachmentService fileAttachmentService;

    // Upload a file and associate it with an existing chat conversation.
    @PostMapping(value = "/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<FileUploadResponse> uploadFile(@RequestParam("conversationId") UUID conversationId, @RequestParam("sessionId") String sessionId, @RequestParam("file") MultipartFile file) {
        // Keep the same local-demo user ID currently used by AgentController.
        FileUploadResponse response = fileAttachmentService.upload("user", conversationId, sessionId, file);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    // Remove an attachment from the current conversation.
    @DeleteMapping("/{attachmentId}")
    public ResponseEntity<Void> deleteAttachment(@PathVariable UUID attachmentId, @RequestParam("conversationId") UUID conversationId) {
        fileAttachmentService.deleteAttachment("user", conversationId, attachmentId);
        return ResponseEntity.noContent().build();
    }
}