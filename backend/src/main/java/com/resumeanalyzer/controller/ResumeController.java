package com.resumeanalyzer.controller;

import com.resumeanalyzer.dto.AnalyzeResponse;
import com.resumeanalyzer.dto.ReportSummaryDto;
import com.resumeanalyzer.service.ResumeAnalysisService;
import com.resumeanalyzer.service.ResumeExtractionService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@RestController
@RequestMapping("/api/resume")
@RequiredArgsConstructor
public class ResumeController {

    private final ResumeExtractionService extractionService;
    private final ResumeAnalysisService analysisService;

    /**
     * Main endpoint: upload resume file + job description text, get back full analysis.
     */
    @PostMapping(value = "/analyze", consumes = "multipart/form-data")
    public ResponseEntity<AnalyzeResponse> analyze(
            @RequestPart("resume") MultipartFile resumeFile,
            @RequestPart("jobDescription") String jobDescription) {

        if (resumeFile == null || resumeFile.isEmpty()) {
            throw new IllegalArgumentException("Resume file is required.");
        }
        if (jobDescription == null || jobDescription.isBlank()) {
            throw new IllegalArgumentException("Job description is required.");
        }

        String resumeText = extractionService.extractText(resumeFile);
        AnalyzeResponse response = analysisService.analyze(
                resumeText, jobDescription, resumeFile.getOriginalFilename());
        return ResponseEntity.ok(response);
    }

    @GetMapping("/reports")
    public ResponseEntity<List<ReportSummaryDto>> listReports() {
        return ResponseEntity.ok(analysisService.listReports());
    }

    @GetMapping("/reports/{id}")
    public ResponseEntity<AnalyzeResponse> getReport(@PathVariable Long id) {
        return ResponseEntity.ok(analysisService.getReport(id));
    }

    @DeleteMapping("/reports/{id}")
    public ResponseEntity<Void> deleteReport(@PathVariable Long id) {
        analysisService.deleteReport(id);
        return ResponseEntity.noContent().build();
    }
}
