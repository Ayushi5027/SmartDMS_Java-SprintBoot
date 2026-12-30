package com.ayushi.smartdms.repository;

import com.ayushi.smartdms.model.Document;
import com.ayushi.smartdms.model.DocumentStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;

public interface DocumentRepository extends JpaRepository<Document, Long>, JpaSpecificationExecutor<Document> {
    List<Document> findByCategoryIgnoreCase(String category);
    List<Document> findByStatus(DocumentStatus status);
    List<Document> findByTitleContainingIgnoreCase(String title);

    @Query("SELECT d FROM Document d WHERE " +
           "LOWER(d.title) LIKE LOWER(CONCAT('%', :keyword, '%')) OR " +
           "LOWER(COALESCE(d.description, '')) LIKE LOWER(CONCAT('%', :keyword, '%')) OR " +
           "LOWER(CAST(COALESCE(d.extractedText, '') AS string)) LIKE LOWER(CONCAT('%', :keyword, '%'))")
    List<Document> searchFullText(@Param("keyword") String keyword);
}