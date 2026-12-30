package com.ayushi.smartdms.service;

import com.ayushi.smartdms.model.Document;
import com.ayushi.smartdms.model.DocumentStatus;
import com.ayushi.smartdms.model.SavedSearch;
import com.ayushi.smartdms.model.User;
import com.ayushi.smartdms.repository.DocumentRepository;
import com.ayushi.smartdms.repository.SavedSearchRepository;
import com.ayushi.smartdms.repository.UserRepository;
import org.springframework.stereotype.Service;

import java.nio.file.Paths;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Service for Module 3: Search and Filtering (full-text OCR search,
 * multi-criteria filtering, tag/metadata search, and saved searches).
 */
@Service
public class SearchService {

    private final DocumentRepository documentRepository;
    private final SavedSearchRepository savedSearchRepository;
    private final UserRepository userRepository;
    private final OcrService ocrService;

    public SearchService(DocumentRepository documentRepository,
                         SavedSearchRepository savedSearchRepository,
                         UserRepository userRepository,
                         OcrService ocrService) {
        this.documentRepository = documentRepository;
        this.savedSearchRepository = savedSearchRepository;
        this.userRepository = userRepository;
        this.ocrService = ocrService;
    }

    public List<Document> fullTextSearch(String keyword) {
        if (keyword == null || keyword.trim().isEmpty()) {
            return documentRepository.findAll();
        }
        return documentRepository.searchFullText(keyword.trim());
    }

    public List<Document> advancedSearch(
            String keyword,
            String category,
            DocumentStatus status,
            String tag,
            String metadataKey,
            String metadataValue,
            String fileType,
            Long uploadedById,
            LocalDate startDate,
            LocalDate endDate) {

        return documentRepository.findAll(
                DocumentSpecification.withFilters(
                        keyword, category, status, tag,
                        metadataKey, metadataValue, fileType,
                        uploadedById, startDate, endDate
                )
        );
    }

    public List<Document> searchByTag(String tag) {
        return advancedSearch(null, null, null, tag, null, null, null, null, null, null);
    }

    public List<Document> searchByMetadata(String key, String value) {
        return advancedSearch(null, null, null, null, key, value, null, null, null, null);
    }

    public Document reExtractOcrText(Long documentId) {
        Document document = documentRepository.findById(documentId)
                .orElseThrow(() -> new RuntimeException("Document not found"));
        String extracted = ocrService.extractText(
                Paths.get(document.getFilePath()),
                document.getFileType(),
                document.getFileName()
        );
        document.setExtractedText(extracted);
        return documentRepository.save(document);
    }

    public Document updateTagsAndMetadata(Long documentId, List<String> tags, Map<String, String> metadata) {
        Document document = documentRepository.findById(documentId)
                .orElseThrow(() -> new RuntimeException("Document not found"));
        if (tags != null) {
            document.setTags(new ArrayList<>(tags));
        }
        if (metadata != null) {
            document.setMetadata(new HashMap<>(metadata));
        }
        return documentRepository.save(document);
    }

    public SavedSearch saveSearch(SavedSearch savedSearch, Long userId) {
        if (userId != null) {
            User user = userRepository.findById(userId)
                    .orElseThrow(() -> new RuntimeException("User not found"));
            savedSearch.setUser(user);
        }
        savedSearch.setCreatedAt(LocalDateTime.now());
        return savedSearchRepository.save(savedSearch);
    }

    public List<SavedSearch> getSavedSearches(Long userId) {
        if (userId != null) {
            return savedSearchRepository.findByUserIdOrderByCreatedAtDesc(userId);
        }
        return savedSearchRepository.findAllByOrderByCreatedAtDesc();
    }

    public List<Document> runSavedSearch(Long savedSearchId) {
        SavedSearch saved = savedSearchRepository.findById(savedSearchId)
                .orElseThrow(() -> new RuntimeException("Saved search not found"));
        return advancedSearch(
                saved.getKeyword(),
                saved.getCategory(),
                saved.getStatus(),
                saved.getTag(),
                saved.getMetadataKey(),
                saved.getMetadataValue(),
                saved.getFileType(),
                saved.getUploadedById(),
                saved.getStartDate(),
                saved.getEndDate()
        );
    }

    public void deleteSavedSearch(Long savedSearchId) {
        if (!savedSearchRepository.existsById(savedSearchId)) {
            throw new RuntimeException("Saved search not found");
        }
        savedSearchRepository.deleteById(savedSearchId);
    }
}
