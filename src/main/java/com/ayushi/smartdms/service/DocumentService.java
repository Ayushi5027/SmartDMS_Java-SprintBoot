package com.ayushi.smartdms.service;

import com.ayushi.smartdms.model.Document;
import com.ayushi.smartdms.model.DocumentStatus;
import com.ayushi.smartdms.model.User;
import com.ayushi.smartdms.repository.DocumentRepository;
import com.ayushi.smartdms.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.util.List;

@Service
public class DocumentService {

    private final DocumentRepository documentRepository;
    private final UserRepository userRepository;
    private final AuditLogService auditLogService;
    private final OcrService ocrService;

    private final String uploadDir = "uploads/";

    public DocumentService(DocumentRepository documentRepository,
                           UserRepository userRepository,
                           AuditLogService auditLogService,
                           OcrService ocrService) {
        this.documentRepository = documentRepository;
        this.userRepository = userRepository;
        this.auditLogService = auditLogService;
        this.ocrService = ocrService;
    }

    public Document uploadDocument(String title, String description, String category, Long userId, MultipartFile file) {
        try {
            User user = userRepository.findById(userId)
                    .orElseThrow(() -> new RuntimeException("User not found"));

            File directory = new File(uploadDir);
            if (!directory.exists()) {
                directory.mkdirs();
            }

            String fileName = System.currentTimeMillis() + "_" + file.getOriginalFilename();
            Path filePath = Paths.get(uploadDir + fileName);
            Files.write(filePath, file.getBytes());

            Document document = new Document();
            document.setTitle(title);
            document.setDescription(description);
            document.setCategory(autoCategory(title, category));
            document.setFileName(fileName);
            document.setFileType(file.getContentType());
            document.setFilePath(filePath.toString());
            document.setFileSize(file.getSize());
            document.setStatus(DocumentStatus.UPLOADED);
            document.setUploadedAt(LocalDateTime.now());
            document.setUploadedBy(user);
            document.setExtractedText(ocrService.extractText(filePath, file.getContentType(), file.getOriginalFilename()));

            Document savedDocument = documentRepository.save(document);

            auditLogService.saveLog(
                    "DOCUMENT_UPLOADED",
                    "Document uploaded successfully",
                    user,
                    savedDocument
            );

            return savedDocument;

        } catch (Exception e) {
            throw new RuntimeException("Could not upload document: " + e.getMessage());
        }
    }

    public List<Document> getAllDocuments() {
        return documentRepository.findAll();
    }

    public Document getDocumentById(Long id) {
        return documentRepository.findById(id)
                .orElseThrow(() -> new RuntimeException("Document not found"));
    }

    public byte[] downloadDocument(Long id) {
        try {
            Document document = getDocumentById(id);

            auditLogService.saveLog(
                    "DOCUMENT_DOWNLOADED",
                    "Document downloaded",
                    document.getUploadedBy(),
                    document
            );

            Path path = Paths.get(document.getFilePath());
            return Files.readAllBytes(path);

        } catch (Exception e) {
            throw new RuntimeException("Could not download document: " + e.getMessage());
        }
    }

    public Document submitForReview(Long id) {
        Document document = getDocumentById(id);
        document.setStatus(DocumentStatus.UNDER_REVIEW);

        Document savedDocument = documentRepository.save(document);

        auditLogService.saveLog(
                "DOCUMENT_SUBMITTED_FOR_REVIEW",
                "Document submitted for review",
                savedDocument.getUploadedBy(),
                savedDocument
        );

        return savedDocument;
    }

    public Document approveDocument(Long id) {
        Document document = getDocumentById(id);
        document.setStatus(DocumentStatus.APPROVED);

        Document savedDocument = documentRepository.save(document);

        auditLogService.saveLog(
                "DOCUMENT_APPROVED",
                "Document approved",
                savedDocument.getUploadedBy(),
                savedDocument
        );

        return savedDocument;
    }

    public Document rejectDocument(Long id) {
        Document document = getDocumentById(id);
        document.setStatus(DocumentStatus.REJECTED);

        Document savedDocument = documentRepository.save(document);

        auditLogService.saveLog(
                "DOCUMENT_REJECTED",
                "Document rejected",
                savedDocument.getUploadedBy(),
                savedDocument
        );

        return savedDocument;
    }

    public List<Document> searchByTitle(String title) {
        return documentRepository.findByTitleContainingIgnoreCase(title);
    }

    public List<Document> filterByCategory(String category) {
        return documentRepository.findByCategoryIgnoreCase(category);
    }

    public List<Document> filterByStatus(DocumentStatus status) {
        return documentRepository.findByStatus(status);
    }

    private String autoCategory(String title, String selectedCategory) {
        String lowerTitle = title.toLowerCase();

        if (lowerTitle.contains("invoice") || lowerTitle.contains("bill")) {
            return "Finance";
        } else if (lowerTitle.contains("offer") || lowerTitle.contains("salary") || lowerTitle.contains("employee")) {
            return "HR";
        } else if (lowerTitle.contains("agreement") || lowerTitle.contains("contract")) {
            return "Legal";
        } else if (lowerTitle.contains("marksheet") || lowerTitle.contains("certificate")) {
            return "Academic";
        }

        return selectedCategory;
    }
}