package com.smartdms.osgi.search.ifce;

import java.nio.file.Path;

/**
 * OSGi service interface for text extraction and OCR (UC 2).
 */
public interface IOcrService {

    /**
     * Extracts searchable plain text from text, PDF, or image files.
     */
    String extractText(Path filePath, String contentType, String originalFilename);
}
