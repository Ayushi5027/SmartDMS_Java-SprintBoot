package com.ayushi.smartdms.repository;

import com.ayushi.smartdms.model.AuditLog;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface AuditLogRepository extends JpaRepository<AuditLog, Long> {
    List<AuditLog> findByDocumentId(Long documentId);
}