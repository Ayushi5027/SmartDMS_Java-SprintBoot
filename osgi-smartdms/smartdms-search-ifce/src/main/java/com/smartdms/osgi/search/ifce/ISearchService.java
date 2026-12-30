package com.smartdms.osgi.search.ifce;

import com.smartdms.osgi.search.model.DocumentRecord;
import com.smartdms.osgi.search.model.DocumentStatus;
import com.smartdms.osgi.search.model.SavedSearchRecord;
import com.smartdms.osgi.search.model.SearchCriteria;

import java.nio.file.Path;
import java.util.List;
import java.util.Map;

/**
 * OSGi service interface for Module 3: Search and Filtering (UC 1 - UC 5).
 */
public interface ISearchService {

    /**
     * Registers a document and extracts its searchable text via IOcrService.
     */
    DocumentRecord indexDocument(String title, String description, String category,
                                 DocumentStatus status, Path filePath, String contentType,
                                 Long uploadedById, String uploadedByName);

    // UC 1: Basic Search & Filter
    List<DocumentRecord> searchByTitle(String title);
    List<DocumentRecord> filterByCategory(String category);
    List<DocumentRecord> filterByStatus(DocumentStatus status);

    // UC 2: OCR Text Extraction & Full-Text Search
    List<DocumentRecord> fullTextSearch(String keyword);
    DocumentRecord reExtractOcrText(Long documentId);

    // UC 3: Advanced Multi-Criteria Filter
    List<DocumentRecord> advancedSearch(SearchCriteria criteria);

    // UC 4: Search by Tag or Metadata
    List<DocumentRecord> searchByTag(String tag);
    List<DocumentRecord> searchByMetadata(String key, String value);
    DocumentRecord updateTagsAndMetadata(Long documentId, List<String> tags, Map<String, String> metadata);

    // UC 5: Manage Saved Searches
    SavedSearchRecord saveSearch(SavedSearchRecord savedSearch, Long userId);
    List<SavedSearchRecord> getSavedSearches(Long userId);
    List<DocumentRecord> runSavedSearch(Long savedSearchId);
    void deleteSavedSearch(Long savedSearchId);
}
