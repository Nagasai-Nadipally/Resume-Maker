package com.resumeanalyzer.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ReportSummaryDto {
    private Long id;
    private String fileName;
    private Integer atsScore;
    private String jobDescription; // included so the Reports page can search/filter by it
    private LocalDateTime createdAt;
}
