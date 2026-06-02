package com.ayushi.smartdms.repository;

import com.ayushi.smartdms.model.Document;
import com.ayushi.smartdms.model.DocumentStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface DocumentRepository extends JpaRepository<Document, Long> {
    List<Document> findByCategoryIgnoreCase(String category);
    List<Document> findByStatus(DocumentStatus status);
    List<Document> findByTitleContainingIgnoreCase(String title);
}