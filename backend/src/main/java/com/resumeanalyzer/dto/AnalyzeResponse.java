package com.resumeanalyzer.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AnalyzeResponse {

    private Long reportId;
    private int atsScore;

    private ScoreBreakdown scoreBreakdown;

    private List<String> matchingSkills;
    private List<String> missingSkills;
    private String experienceSummary;
    private List<String> suggestions;
    private List<BulletImprovement> improvedBullets;

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class ScoreBreakdown {
        private int skillsMatch;
        private int experienceMatch;
        private int keywordMatch;
        private int formattingClarity;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    @Builder
    public static class BulletImprovement {
        private String original;
        private String improved;
    }
}
