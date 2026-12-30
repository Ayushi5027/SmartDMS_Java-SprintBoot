package com.smartdms.osgi.search.impl;

import com.smartdms.osgi.search.ifce.IOcrService;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.TimeUnit;

/**
 * OSGi implementation of IOcrService mirroring Spring Boot OcrService.
 */
public class OcrServiceImpl implements IOcrService {

    private static final int MAX_TEXT_LENGTH = 50_000;
    private static final Set<String> TEXT_EXTENSIONS = Set.of("txt", "csv", "md", "json", "xml", "log");
    private static final Set<String> IMAGE_EXTENSIONS = Set.of("png", "jpg", "jpeg", "tiff", "tif", "bmp", "gif", "webp");

    @Override
    public String extractText(Path filePath, String contentType, String originalFilename) {
        if (filePath == null || !Files.exists(filePath)) {
            return "";
        }
        String ext = getExtension(originalFilename != null ? originalFilename : filePath.getFileName().toString());
        try {
            String raw = "";
            if (TEXT_EXTENSIONS.contains(ext) || (contentType != null && contentType.startsWith("text/"))) {
                raw = Files.readString(filePath, StandardCharsets.UTF_8);
            } else if ("pdf".equals(ext) || "application/pdf".equalsIgnoreCase(contentType)) {
                raw = extractFromPdf(filePath);
            } else if (IMAGE_EXTENSIONS.contains(ext) || (contentType != null && contentType.startsWith("image/"))) {
                raw = extractFromImageWithTesseract(filePath);
            }
            return normalizeAndCap(raw);
        } catch (Exception ex) {
            return "";
        }
    }

    private String extractFromPdf(Path filePath) throws Exception {
        try (PDDocument pdf = Loader.loadPDF(filePath.toFile())) {
            PDFTextStripper stripper = new PDFTextStripper();
            return stripper.getText(pdf);
        }
    }

    private String extractFromImageWithTesseract(Path filePath) {
        try {
            ProcessBuilder pb = new ProcessBuilder("tesseract", filePath.toAbsolutePath().toString(), "stdout", "--psm", "3");
            pb.redirectErrorStream(true);
            Process process = pb.start();
            boolean finished = process.waitFor(15, TimeUnit.SECONDS);
            if (!finished) {
                process.destroyForcibly();
                return "";
            }
            if (process.exitValue() == 0) {
                return new String(process.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
            }
        } catch (Exception ignored) {
            // Tesseract CLI not installed; graceful fallback matching Spring Boot OcrService
        }
        return "";
    }

    private String normalizeAndCap(String raw) {
        if (raw == null) {
            return "";
        }
        String normalized = raw.replace("\r\n", "\n").trim();
        if (normalized.length() > MAX_TEXT_LENGTH) {
            return normalized.substring(0, MAX_TEXT_LENGTH);
        }
        return normalized;
    }

    private String getExtension(String filename) {
        if (filename == null) {
            return "";
        }
        int dot = filename.lastIndexOf('.');
        if (dot < 0 || dot == filename.length() - 1) {
            return "";
        }
        return filename.substring(dot + 1).toLowerCase(Locale.ROOT);
    }
}
