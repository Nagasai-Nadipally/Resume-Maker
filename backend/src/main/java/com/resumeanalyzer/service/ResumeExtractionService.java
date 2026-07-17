package com.resumeanalyzer.service;

import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.apache.poi.xwpf.extractor.XWPFWordExtractor;
import org.apache.poi.xwpf.usermodel.XWPFDocument;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.util.Locale;

/**
 * Extracts raw text from an uploaded resume file (PDF or DOCX).
 */
@Service
public class ResumeExtractionService {

    public String extractText(MultipartFile file) {
        String fileName = file.getOriginalFilename();
        if (fileName == null) {
            throw new IllegalArgumentException("Uploaded file has no name.");
        }
        String lower = fileName.toLowerCase(Locale.ROOT);

        try {
            if (lower.endsWith(".pdf")) {
                return extractFromPdf(file);
            } else if (lower.endsWith(".docx")) {
                return extractFromDocx(file);
            } else {
                throw new IllegalArgumentException(
                        "Unsupported file type. Please upload a PDF or DOCX resume.");
            }
        } catch (IOException e) {
            throw new RuntimeException("Failed to read resume file: " + e.getMessage(), e);
        }
    }

    private String extractFromPdf(MultipartFile file) throws IOException {
        try (InputStream is = file.getInputStream();
             PDDocument document = Loader.loadPDF(is.readAllBytes())) {
            PDFTextStripper stripper = new PDFTextStripper();
            return stripper.getText(document);
        }
    }

    private String extractFromDocx(MultipartFile file) throws IOException {
        try (InputStream is = file.getInputStream();
             XWPFDocument document = new XWPFDocument(is);
             XWPFWordExtractor extractor = new XWPFWordExtractor(document)) {
            return extractor.getText();
        }
    }
}
