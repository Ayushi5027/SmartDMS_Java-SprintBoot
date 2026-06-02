package com.ayushi.smartdms.controller;

import com.ayushi.smartdms.model.Document;
import com.ayushi.smartdms.model.DocumentStatus;
import com.ayushi.smartdms.service.DocumentService;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@RestController
@RequestMapping("/api/documents")
@CrossOrigin("*")
public class DocumentController {

    private final DocumentService documentService;

    public DocumentController(DocumentService documentService) {
        this.documentService = documentService;
    }

    @PostMapping(value = "/upload", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public Document uploadDocument(
            @RequestParam("title") String title,
            @RequestParam("description") String description,
            @RequestParam("category") String category,
            @RequestParam("userId") Long userId,
            @RequestParam("file") MultipartFile file) {

        return documentService.uploadDocument(title, description, category, userId, file);
    }

    @GetMapping
    public List<Document> getAllDocuments() {
        return documentService.getAllDocuments();
    }

    @GetMapping("/{id}")
    public Document getDocumentById(@PathVariable Long id) {
        return documentService.getDocumentById(id);
    }

    @GetMapping("/download/{id}")
    public ResponseEntity<byte[]> downloadDocument(@PathVariable Long id) {
        Document document = documentService.getDocumentById(id);
        byte[] fileData = documentService.downloadDocument(id);

        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(document.getFileType()))
                .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + document.getFileName() + "\"")
                .body(fileData);
    }

    @PutMapping("/{id}/submit-review")
    public Document submitForReview(@PathVariable Long id) {
        return documentService.submitForReview(id);
    }

    @PutMapping("/{id}/approve")
    public Document approveDocument(@PathVariable Long id) {
        return documentService.approveDocument(id);
    }

    @PutMapping("/{id}/reject")
    public Document rejectDocument(@PathVariable Long id) {
        return documentService.rejectDocument(id);
    }

    @GetMapping("/search")
    public List<Document> searchByTitle(@RequestParam String title) {
        return documentService.searchByTitle(title);
    }

    @GetMapping("/filter/category")
    public List<Document> filterByCategory(@RequestParam String category) {
        return documentService.filterByCategory(category);
    }

    @GetMapping("/filter/status")
    public List<Document> filterByStatus(@RequestParam DocumentStatus status) {
        return documentService.filterByStatus(status);
    }
}