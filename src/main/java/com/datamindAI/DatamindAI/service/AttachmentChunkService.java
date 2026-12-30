
package com.datamindAI.DatamindAI.service;

import com.datamindAI.DatamindAI.dto.ExtractedFileContent;
import com.datamindAI.DatamindAI.entity.AttachmentChunk;
import com.datamindAI.DatamindAI.repository.AttachmentChunkRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
public class AttachmentChunkService {

    private final AttachmentChunkRepository chunkRepository;

    @Value("${datamind.files.chunk-size:12000}")
    private int chunkSize;

    @Value("${datamind.files.max-chunks:500}")
    private int maxChunks;

    @Transactional(transactionManager = "chatTransactionManager")
    public void saveChunks(UUID fileBlobId, ExtractedFileContent extractedContent) {

        if (fileBlobId == null || extractedContent == null) {
            throw new IllegalArgumentException("File information is required.");
        }

        String text = extractedContent.extractedText();

        if (text == null || text.isBlank()) {
            throw new IllegalArgumentException("Extracted file content is empty.");
        }

        // Avoid saving duplicate chunks for the same shared file.
        if (chunkRepository.findByFileBlobIdOrderByChunkIndexAsc(fileBlobId).size() > 0) {
            log.info("Chunks already exist for file blob: {}", fileBlobId);
            return;
        }

        List<String> chunks = splitText(text);

        if (chunks.size() > maxChunks) {
            throw new IllegalArgumentException(
                    "File content exceeds the maximum allowed number of chunks."
            );
        }

        List<AttachmentChunk> entities = new ArrayList<>();

        for (int i = 0; i < chunks.size(); i++) {
            String chunkText = chunks.get(i);

            AttachmentChunk chunk = new AttachmentChunk();
            chunk.setFileBlobId(fileBlobId);
            chunk.setChunkIndex(i);
            chunk.setContent(chunkText);
            chunk.setCharacterCount(chunkText.length());

            entities.add(chunk);
        }

        chunkRepository.saveAll(entities);

        log.info("Saved {} chunks for file blob: {}", entities.size(), fileBlobId);
    }

    @Transactional(transactionManager = "chatTransactionManager")
    public void deleteChunks(UUID fileBlobId) {

        if (fileBlobId == null) {
            return;
        }

        chunkRepository.deleteByFileBlobId(fileBlobId);
        log.info("Deleted chunks for file blob: {}", fileBlobId);
    }

    private List<String> splitText(String text) {

        List<String> chunks = new ArrayList<>();

        int start = 0;

        while (start < text.length()) {

            int end = Math.min(start + chunkSize, text.length());

            // Prefer a whitespace boundary so words are not cut unnecessarily.
            if (end < text.length()) {
                int whitespace = text.lastIndexOf(' ', end);

                if (whitespace > start) {
                    end = whitespace;
                }
            }

            String chunk = text.substring(start, end).trim();

            if (!chunk.isEmpty()) {
                chunks.add(chunk);
            }

            start = end;

            while (start < text.length() && Character.isWhitespace(text.charAt(start))) {
                start++;
            }
        }

        return chunks;
    }
}
