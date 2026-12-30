package com.ayushi.smartdms.controller;

import com.ayushi.smartdms.model.Document;
import com.ayushi.smartdms.model.DocumentStatus;
import com.ayushi.smartdms.model.SavedSearch;
import com.ayushi.smartdms.service.SearchService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/search")
@CrossOrigin("*")
public class SearchController {

    private final SearchService searchService;

    public SearchController(SearchService searchService) {
        this.searchService = searchService;
    }

    @GetMapping("/full-text")
    public List<Document> fullTextSearch(@RequestParam(required = false) String q) {
        return searchService.fullTextSearch(q);
    }

    @GetMapping("/advanced")
    public List<Document> advancedSearch(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) String category,
            @RequestParam(required = false) DocumentStatus status,
            @RequestParam(required = false) String tag,
            @RequestParam(required = false) String metadataKey,
            @RequestParam(required = false) String metadataValue,
            @RequestParam(required = false) String fileType,
            @RequestParam(required = false) Long uploadedById,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate) {

        return searchService.advancedSearch(
                keyword, category, status, tag,
                metadataKey, metadataValue, fileType,
                uploadedById, startDate, endDate
        );
    }

    @GetMapping("/tags")
    public List<Document> searchByTag(@RequestParam String tag) {
        return searchService.searchByTag(tag);
    }

    @GetMapping("/metadata")
    public List<Document> searchByMetadata(
            @RequestParam(required = false) String key,
            @RequestParam(required = false) String value) {
        return searchService.searchByMetadata(key, value);
    }

    @PostMapping("/documents/{id}/ocr")
    public Document reExtractOcr(@PathVariable Long id) {
        return searchService.reExtractOcrText(id);
    }

    @PutMapping("/documents/{id}/tags-metadata")
    public Document updateTagsAndMetadata(
            @PathVariable Long id,
            @RequestBody TagsMetadataRequest request) {
        return searchService.updateTagsAndMetadata(id, request.tags(), request.metadata());
    }

    @PostMapping("/saved")
    public SavedSearch saveSearch(
            @RequestBody SavedSearch savedSearch,
            @RequestParam(required = false) Long userId) {
        return searchService.saveSearch(savedSearch, userId);
    }

    @GetMapping("/saved")
    public List<SavedSearch> getSavedSearches(@RequestParam(required = false) Long userId) {
        return searchService.getSavedSearches(userId);
    }

    @GetMapping("/saved/{id}/run")
    public List<Document> runSavedSearch(@PathVariable Long id) {
        return searchService.runSavedSearch(id);
    }

    @DeleteMapping("/saved/{id}")
    public ResponseEntity<Void> deleteSavedSearch(@PathVariable Long id) {
        searchService.deleteSavedSearch(id);
        return ResponseEntity.noContent().build();
    }

    public record TagsMetadataRequest(List<String> tags, Map<String, String> metadata) {
    }
}
