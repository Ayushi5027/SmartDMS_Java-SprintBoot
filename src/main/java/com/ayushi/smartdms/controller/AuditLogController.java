package com.ayushi.smartdms.controller;

import com.ayushi.smartdms.model.AuditLog;
import com.ayushi.smartdms.service.AuditLogService;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/audit-logs")
@CrossOrigin("*")
public class AuditLogController {

    private final AuditLogService auditLogService;

    public AuditLogController(AuditLogService auditLogService) {
        this.auditLogService = auditLogService;
    }

    @GetMapping
    public List<AuditLog> getAllLogs() {
        return auditLogService.getAllLogs();
    }

    @GetMapping("/document/{documentId}")
    public List<AuditLog> getLogsByDocumentId(@PathVariable Long documentId) {
        return auditLogService.getLogsByDocumentId(documentId);
    }
}