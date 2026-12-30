package com.ayushi.smartdms.service;

import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.springframework.stereotype.Service;

import java.io.BufferedReader;
import java.io.File;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import java.util.Set;

/**
 * Lightweight OCR and text extraction service for full-text document search.
 * Supports plain text files, PDFs (via Apache PDFBox), and images (via Tesseract CLI if installed).
 */
@Service
public class OcrService {

    private static final int MAX_TEXT_LENGTH = 50_000;
    private static final Set<String> TEXT_EXTENSIONS = Set.of(".txt", ".csv", ".md", ".json", ".xml", ".log");
    private static final Set<String> IMAGE_EXTENSIONS = Set.of(".png", ".jpg", ".jpeg", ".bmp", ".tif", ".tiff");

    public String extractText(Path filePath, String contentType, String originalFilename) {
        if (filePath == null || !Files.exists(filePath)) {
            return "";
        }

        String name = (originalFilename != null ? originalFilename : filePath.getFileName().toString())
                .toLowerCase(Locale.ROOT);
        String type = contentType != null ? contentType.toLowerCase(Locale.ROOT) : "";

        try {
            String extracted;
            if (name.endsWith(".pdf") || type.contains("pdf")) {
                extracted = extractFromPdf(filePath.toFile());
            } else if (TEXT_EXTENSIONS.stream().anyMatch(name::endsWith) || type.startsWith("text/")) {
                extracted = Files.readString(filePath, StandardCharsets.UTF_8);
            } else if (IMAGE_EXTENSIONS.stream().anyMatch(name::endsWith) || type.startsWith("image/")) {
                extracted = extractFromImageWithTesseract(filePath);
            } else {
                extracted = "";
            }
            return normalizeAndTruncate(extracted);
        } catch (Exception e) {
            return "";
        }
    }

    private String extractFromPdf(File pdfFile) {
        try (PDDocument document = Loader.loadPDF(pdfFile)) {
            PDFTextStripper stripper = new PDFTextStripper();
            return stripper.getText(document);
        } catch (Exception e) {
            return "";
        }
    }

    private String extractFromImageWithTesseract(Path imagePath) {
        try {
            ProcessBuilder pb = new ProcessBuilder("tesseract", imagePath.toAbsolutePath().toString(), "stdout");
            pb.redirectErrorStream(true);
            Process process = pb.start();
            StringBuilder output = new StringBuilder();
            try (BufferedReader reader = new BufferedReader(
                    new InputStreamReader(process.getInputStream(), StandardCharsets.UTF_8))) {
                String line;
                while ((line = reader.readLine()) != null) {
                    output.append(line).append('\n');
                }
            }
            int exitCode = process.waitFor();
            return exitCode == 0 ? output.toString() : "";
        } catch (Exception e) {
            // Tesseract binary not installed on host; fail gracefully so uploads still succeed
            return "";
        }
    }

    private String normalizeAndTruncate(String text) {
        if (text == null) {
            return "";
        }
        String trimmed = text.trim();
        if (trimmed.length() > MAX_TEXT_LENGTH) {
            return trimmed.substring(0, MAX_TEXT_LENGTH);
        }
        return trimmed;
    }
}
