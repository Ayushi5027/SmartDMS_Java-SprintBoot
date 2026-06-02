package com.ayushi.smartdms.service;

import com.ayushi.smartdms.model.AuditLog;
import com.ayushi.smartdms.model.Document;
import com.ayushi.smartdms.model.User;
import com.ayushi.smartdms.repository.AuditLogRepository;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class AuditLogService {

    private final AuditLogRepository auditLogRepository;

    public AuditLogService(AuditLogRepository auditLogRepository) {
        this.auditLogRepository = auditLogRepository;
    }

    public void saveLog(String action, String remarks, User user, Document document) {
        AuditLog auditLog = new AuditLog();
        auditLog.setAction(action);
        auditLog.setRemarks(remarks);
        auditLog.setTimestamp(LocalDateTime.now());
        auditLog.setUser(user);
        auditLog.setDocument(document);

        auditLogRepository.save(auditLog);
    }

    public List<AuditLog> getAllLogs() {
        return auditLogRepository.findAll();
    }

    public List<AuditLog> getLogsByDocumentId(Long documentId) {
        return auditLogRepository.findByDocumentId(documentId);
    }
}