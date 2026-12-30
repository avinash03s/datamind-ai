
package com.datamindAI.DatamindAI.service;

import com.datamindAI.DatamindAI.entity.AttachmentChunk;
import com.datamindAI.DatamindAI.entity.ChatAttachment;
import com.datamindAI.DatamindAI.exception.FileProcessingException;
import com.datamindAI.DatamindAI.repository.AttachmentChunkRepository;
import com.datamindAI.DatamindAI.repository.ChatAttachmentRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.regex.Pattern;

@Service
@RequiredArgsConstructor
@Slf4j
public class FileContextService {

    private static final Pattern WORD_PATTERN = Pattern.compile("[a-zA-Z0-9_]{2,}");

    private static final Set<String> STOP_WORDS = Set.of(
            "the", "and", "for", "are", "was", "were",
            "what", "when", "where", "which", "who",
            "how", "can", "could", "would", "should",
            "this", "that", "these", "those",
            "from", "with", "about", "please",
            "show", "tell", "give", "explain",
            "file", "document", "uploaded"
    );

    private final AttachmentChunkRepository chunkRepository;
    private final ChatAttachmentRepository attachmentRepository;
    private final ChatHistoryService chatHistoryService;

    @Value("${datamind.files.max-context-chunks:6}")
    private int maxContextChunks;

    @Value("${datamind.files.max-context-characters:60000}")
    private int maxContextCharacters;

    /**
     * Retrieves relevant document chunks from READY attachments
     * belonging to the current conversation only.
     */
    public String buildFileContext(String userId, UUID conversationId, String question) {

        if (userId == null || userId.isBlank() || conversationId == null) {
            throw new FileProcessingException("Valid conversation information is required.");
        }

        if (maxContextChunks <= 0 || maxContextCharacters <= 0) {
            throw new FileProcessingException("Invalid file context configuration.");
        }

        // Verify conversation ownership before accessing its files.
        chatHistoryService.getConversation(conversationId, userId);

        // Only successfully processed attachments are allowed into AI context.
        List<ChatAttachment> readyAttachments = attachmentRepository.findByConversationIdAndStatusOrderByCreatedAtAsc(conversationId, "READY");

        if (readyAttachments.isEmpty()) {
            log.debug("No READY attachments found for conversation: {}", conversationId);
            return "";
        }

        // Collect unique blob IDs so duplicate attachments don't repeat chunks.
        Set<UUID> fileBlobIds = new LinkedHashSet<>();
        Map<UUID, String> fileNames = new HashMap<>();

        for (ChatAttachment attachment : readyAttachments) {

            if (attachment.getFileBlob() == null) {
                continue;
            }

            UUID fileBlobId = attachment.getFileBlob().getId();

            fileBlobIds.add(fileBlobId);
            fileNames.putIfAbsent(fileBlobId, attachment.getOriginalFilename());
        }

        // Fetch chunks only for shared files referenced by this conversation.
        List<AttachmentChunk> chunks = new ArrayList<>();

        for (UUID fileBlobId : fileBlobIds) {
            chunks.addAll(chunkRepository.findByFileBlobIdOrderByChunkIndexAsc(fileBlobId));
        }

        if (chunks.isEmpty()) {
            log.debug("No document chunks found for READY attachments in conversation: {}", conversationId);
            return "";
        }

        Set<String> questionWords = extractKeywords(question);

        // Rank chunks by matching words from the user's question.
        List<ScoredChunk> rankedChunks = new ArrayList<>();

        for (AttachmentChunk chunk : chunks) {

            int score = calculateScore(chunk.getContent(), questionWords);

            rankedChunks.add(new ScoredChunk(chunk, score));
        }

        rankedChunks.sort(Comparator.comparingInt(ScoredChunk::score).reversed()
                .thenComparingInt(
                        item -> item.chunk().getChunkIndex())
                .thenComparing(
                        item -> item.chunk().getFileBlobId()));

        StringBuilder context = new StringBuilder();

        int selectedCount = 0;

        for (ScoredChunk item : rankedChunks) {

            if (selectedCount >= maxContextChunks) {
                break;
            }

            AttachmentChunk chunk = item.chunk();

            String chunkText = chunk.getContent();

            int remainingCharacters = maxContextCharacters - context.length();

            if (remainingCharacters <= 0) {
                break;
            }

            if (chunkText.length() > remainingCharacters) {
                chunkText = chunkText.substring(0, remainingCharacters);
            }

            if (chunkText.isBlank()) {
                continue;
            }

            context.append("\n\n")
                    .append("[File: ")
                    .append(fileNames.getOrDefault(
                            chunk.getFileBlobId(),
                            "Uploaded document"
                    ))
                    .append(", Chunk: ")
                    .append(chunk.getChunkIndex())
                    .append("]\n")
                    .append(chunkText);

            selectedCount++;

            if (context.length() >= maxContextCharacters) {
                break;
            }
        }

        log.info("File context prepared. Conversation: {}, READY attachments: {}, Unique files: {}, Available chunks: {}, Selected chunks: {}",
                conversationId, readyAttachments.size(), fileBlobIds.size(), chunks.size(), selectedCount);
        return context.toString();
    }

    private Set<String> extractKeywords(String question) {

        if (question == null || question.isBlank()) {
            return Set.of();
        }

        var matcher = WORD_PATTERN.matcher(question.toLowerCase(Locale.ROOT));

        Set<String> words = new HashSet<>();

        while (matcher.find()) {
            String word = matcher.group();
            if (!STOP_WORDS.contains(word)) {
                words.add(word);
            }
        }

        return words;
    }

    private int calculateScore(String content, Set<String> questionWords) {

        if (questionWords.isEmpty()) {
            return 0;
        }

        String normalizedContent = content.toLowerCase(Locale.ROOT);

        int score = 0;

        for (String word : questionWords) {

            if (normalizedContent.contains(word)) {
                score++;
            }
        }

        return score;
    }

    private record ScoredChunk(AttachmentChunk chunk, int score) {
    }
}
