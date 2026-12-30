package com.smartdms.osgi.search.impl;

import com.smartdms.osgi.search.ifce.IOcrService;
import com.smartdms.osgi.search.ifce.ISearchService;
import com.smartdms.osgi.search.model.DocumentRecord;
import com.smartdms.osgi.search.model.DocumentStatus;
import com.smartdms.osgi.search.model.SavedSearchRecord;
import com.smartdms.osgi.search.model.SearchCriteria;
import org.osgi.framework.ServiceReference;
import org.osgi.service.component.ComponentContext;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;
import java.util.stream.Collectors;

/**
 * OSGi implementation of ISearchService with full Module 3 feature parity.
 */
public class SearchServiceImpl implements ISearchService {

    private final Map<Long, DocumentRecord> documents = new ConcurrentHashMap<>();
    private final Map<Long, SavedSearchRecord> savedSearches = new ConcurrentHashMap<>();
    private final AtomicLong docSeq = new AtomicLong(1);
    private final AtomicLong savedSeq = new AtomicLong(1);

    private ComponentContext context;
    private ServiceReference<IOcrService> ocrRef;
    private volatile IOcrService ocrService;

    public void activate(ComponentContext context) {
        this.context = context;
        if (ocrRef != null && context != null) {
            this.ocrService = context.locateService("ocrService", ocrRef);
        }
    }

    public void gotOcrService(ServiceReference<IOcrService> reference) {
        this.ocrRef = reference;
        if (context != null) {
            this.ocrService = context.locateService("ocrService", reference);
        } else if (reference != null && reference.getBundle() != null) {
            this.ocrService = reference.getBundle().getBundleContext().getService(reference);
        }
    }

    public void lostOcrService(ServiceReference<IOcrService> reference) {
        if (this.ocrRef == reference) {
            this.ocrRef = null;
            this.ocrService = null;
        }
    }

    @Override
    public DocumentRecord indexDocument(String title, String description, String category,
                                        DocumentStatus status, Path filePath, String contentType,
                                        Long uploadedById, String uploadedByName) {
        DocumentRecord doc = new DocumentRecord();
        doc.setId(docSeq.getAndIncrement());
        doc.setTitle(title);
        doc.setDescription(description);
        doc.setCategory(category);
        doc.setStatus(status != null ? status : DocumentStatus.UPLOADED);
        doc.setUploadedAt(LocalDateTime.now());
        doc.setUploadedById(uploadedById);
        doc.setUploadedByName(uploadedByName);
        doc.setFileType(contentType);

        if (filePath != null) {
            doc.setFileName(filePath.getFileName().toString());
            doc.setFilePath(filePath.toString());
            try {
                doc.setFileSize(Files.size(filePath));
            } catch (Exception ignored) {
                doc.setFileSize(0L);
            }
            doc.setExtractedText(ocrService != null
                    ? ocrService.extractText(filePath, contentType, doc.getFileName())
                    : "");
        } else {
            doc.setExtractedText("");
        }

        documents.put(doc.getId(), doc);
        return doc;
    }

    // UC 1: Basic Search & Filter
    @Override
    public List<DocumentRecord> searchByTitle(String title) {
        if (isBlank(title)) {
            return new ArrayList<>(documents.values());
        }
        String needle = title.toLowerCase(Locale.ROOT);
        return documents.values().stream()
                .filter(d -> d.getTitle() != null && d.getTitle().toLowerCase(Locale.ROOT).contains(needle))
                .collect(Collectors.toList());
    }

    @Override
    public List<DocumentRecord> filterByCategory(String category) {
        if (isBlank(category)) {
            return new ArrayList<>(documents.values());
        }
        return documents.values().stream()
                .filter(d -> d.getCategory() != null && d.getCategory().equalsIgnoreCase(category.trim()))
                .collect(Collectors.toList());
    }

    @Override
    public List<DocumentRecord> filterByStatus(DocumentStatus status) {
        if (status == null) {
            return new ArrayList<>(documents.values());
        }
        return documents.values().stream()
                .filter(d -> d.getStatus() == status)
                .collect(Collectors.toList());
    }

    // UC 2: OCR Text Extraction & Full-Text Search
    @Override
    public List<DocumentRecord> fullTextSearch(String keyword) {
        if (isBlank(keyword)) {
            return new ArrayList<>(documents.values());
        }
        String needle = keyword.trim().toLowerCase(Locale.ROOT);
        return documents.values().stream()
                .filter(d -> containsIgnoreCase(d.getTitle(), needle)
                        || containsIgnoreCase(d.getDescription(), needle)
                        || containsIgnoreCase(d.getExtractedText(), needle))
                .collect(Collectors.toList());
    }

    @Override
    public DocumentRecord reExtractOcrText(Long documentId) {
        DocumentRecord doc = documents.get(documentId);
        if (doc == null) {
            throw new RuntimeException("Document not found");
        }
        if (ocrService != null && doc.getFilePath() != null) {
            String extracted = ocrService.extractText(Paths.get(doc.getFilePath()), doc.getFileType(), doc.getFileName());
            doc.setExtractedText(extracted);
        }
        return doc;
    }

    // UC 3: Advanced Multi-Criteria Filter
    @Override
    public List<DocumentRecord> advancedSearch(SearchCriteria criteria) {
        if (criteria == null) {
            return new ArrayList<>(documents.values());
        }
        if (criteria.getStartDate() != null && criteria.getEndDate() != null
                && criteria.getStartDate().isAfter(criteria.getEndDate())) {
            throw new IllegalArgumentException("startDate cannot be after endDate");
        }

        return documents.values().stream()
                .filter(d -> matchesCriteria(d, criteria))
                .collect(Collectors.toList());
    }

    private boolean matchesCriteria(DocumentRecord doc, SearchCriteria c) {
        if (!isBlank(c.getKeyword())) {
            String kw = c.getKeyword().trim().toLowerCase(Locale.ROOT);
            boolean hit = containsIgnoreCase(doc.getTitle(), kw)
                    || containsIgnoreCase(doc.getDescription(), kw)
                    || containsIgnoreCase(doc.getExtractedText(), kw);
            if (!hit) return false;
        }
        if (!isBlank(c.getCategory())) {
            if (doc.getCategory() == null || !doc.getCategory().equalsIgnoreCase(c.getCategory().trim())) {
                return false;
            }
        }
        if (c.getStatus() != null && doc.getStatus() != c.getStatus()) {
            return false;
        }
        if (!isBlank(c.getFileType())) {
            if (doc.getFileType() == null || !doc.getFileType().toLowerCase(Locale.ROOT)
                    .contains(c.getFileType().trim().toLowerCase(Locale.ROOT))) {
                return false;
            }
        }
        if (c.getUploadedById() != null && !c.getUploadedById().equals(doc.getUploadedById())) {
            return false;
        }
        if (c.getStartDate() != null) {
            LocalDateTime start = c.getStartDate().atStartOfDay();
            if (doc.getUploadedAt() == null || doc.getUploadedAt().isBefore(start)) {
                return false;
            }
        }
        if (c.getEndDate() != null) {
            LocalDateTime end = c.getEndDate().atTime(LocalTime.MAX);
            if (doc.getUploadedAt() == null || doc.getUploadedAt().isAfter(end)) {
                return false;
            }
        }
        if (!isBlank(c.getTag())) {
            String targetTag = c.getTag().trim().toLowerCase(Locale.ROOT);
            boolean tagMatch = doc.getTags().stream()
                    .anyMatch(t -> t != null && t.toLowerCase(Locale.ROOT).equals(targetTag));
            if (!tagMatch) return false;
        }
        if (!isBlank(c.getMetadataKey()) || !isBlank(c.getMetadataValue())) {
            boolean metaMatch = doc.getMetadata().entrySet().stream().anyMatch(e -> {
                boolean keyOk = isBlank(c.getMetadataKey())
                        || (e.getKey() != null && e.getKey().equalsIgnoreCase(c.getMetadataKey().trim()));
                boolean valOk = isBlank(c.getMetadataValue())
                        || (e.getValue() != null && e.getValue().toLowerCase(Locale.ROOT)
                        .contains(c.getMetadataValue().trim().toLowerCase(Locale.ROOT)));
                return keyOk && valOk;
            });
            if (!metaMatch) return false;
        }
        return true;
    }

    // UC 4: Search by Tag or Metadata
    @Override
    public List<DocumentRecord> searchByTag(String tag) {
        if (isBlank(tag)) {
            throw new IllegalArgumentException("tag must not be blank");
        }
        SearchCriteria c = new SearchCriteria();
        c.setTag(tag);
        return advancedSearch(c);
    }

    @Override
    public List<DocumentRecord> searchByMetadata(String key, String value) {
        SearchCriteria c = new SearchCriteria();
        c.setMetadataKey(key);
        c.setMetadataValue(value);
        return advancedSearch(c);
    }

    @Override
    public DocumentRecord updateTagsAndMetadata(Long documentId, List<String> tags, Map<String, String> metadata) {
        DocumentRecord doc = documents.get(documentId);
        if (doc == null) {
            throw new RuntimeException("Document not found");
        }
        if (tags != null) {
            doc.setTags(tags);
        }
        if (metadata != null) {
            doc.setMetadata(metadata);
        }
        return doc;
    }

    // UC 5: Manage Saved Searches
    @Override
    public SavedSearchRecord saveSearch(SavedSearchRecord savedSearch, Long userId) {
        if (savedSearch == null || isBlank(savedSearch.getName())) {
            throw new IllegalArgumentException("Saved search name is mandatory");
        }
        savedSearch.setId(savedSeq.getAndIncrement());
        savedSearch.setUserId(userId);
        savedSearch.setCreatedAt(LocalDateTime.now());
        savedSearches.put(savedSearch.getId(), savedSearch);
        return savedSearch;
    }

    @Override
    public List<SavedSearchRecord> getSavedSearches(Long userId) {
        return savedSearches.values().stream()
                .filter(s -> userId == null || userId.equals(s.getUserId()))
                .sorted(Comparator.comparing(SavedSearchRecord::getCreatedAt).reversed())
                .collect(Collectors.toList());
    }

    @Override
    public List<DocumentRecord> runSavedSearch(Long savedSearchId) {
        SavedSearchRecord saved = savedSearches.get(savedSearchId);
        if (saved == null) {
            throw new RuntimeException("Saved search not found");
        }
        SearchCriteria c = new SearchCriteria();
        c.setKeyword(saved.getKeyword());
        c.setCategory(saved.getCategory());
        c.setStatus(saved.getStatus());
        c.setTag(saved.getTag());
        c.setMetadataKey(saved.getMetadataKey());
        c.setMetadataValue(saved.getMetadataValue());
        c.setFileType(saved.getFileType());
        c.setUploadedById(saved.getUploadedById());
        c.setStartDate(saved.getStartDate());
        c.setEndDate(saved.getEndDate());
        return advancedSearch(c);
    }

    @Override
    public void deleteSavedSearch(Long savedSearchId) {
        if (savedSearches.remove(savedSearchId) == null) {
            throw new RuntimeException("Saved search not found");
        }
    }

    private boolean isBlank(String s) {
        return s == null || s.trim().isEmpty();
    }

    private boolean containsIgnoreCase(String field, String needle) {
        return field != null && field.toLowerCase(Locale.ROOT).contains(needle);
    }
}
