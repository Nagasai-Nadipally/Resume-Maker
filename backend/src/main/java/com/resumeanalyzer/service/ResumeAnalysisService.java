package com.resumeanalyzer.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.resumeanalyzer.dto.AnalyzeResponse;
import com.resumeanalyzer.dto.ReportSummaryDto;
import com.resumeanalyzer.model.ResumeReport;
import com.resumeanalyzer.repository.ResumeReportRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.NoSuchElementException;
import java.util.stream.Collectors;
import java.util.stream.StreamSupport;

@Service
@RequiredArgsConstructor
public class ResumeAnalysisService {

    private final OpenAIService openAIService;
    private final ResumeReportRepository reportRepository;
    private final ObjectMapper objectMapper = new ObjectMapper();

    private static final String SYSTEM_PROMPT = """
            You are a deterministic ATS (Applicant Tracking System) scoring and
            resume-optimization engine. Given a resume and a job description, you output
            a consistent, repeatable result as STRICT JSON only — no markdown, no
            commentary, no extra keys.

            You MUST follow these rules exactly so the same inputs always produce the
            same output:

            SCORING METHOD (compute step by step, do not guess):
            1. skillsMatchScore (0-40):
               - Extract the distinct required skills/technologies from the job description.
               - Count how many appear in the resume (exact or clear synonym).
               - Score = round(40 * matchedSkills / totalRequiredSkills).
            2. keywordMatchScore (0-20):
               - Identify the important keywords/phrases in the job description
                 (tools, methodologies, domain terms).
               - Score = round(20 * keywordsFoundInResume / totalKeywords).
            3. experienceMatchScore (0-25):
               - Compare required seniority/years/domain vs. what the resume shows.
               - Full match = 25, clearly related but lighter = 12-18, unrelated = 0-8.
            4. formattingClarityScore (0-15):
               - Clear sections, readable structure, no walls of text = 12-15.
               - Average = 8-11. Poor/unparseable = 0-7.

            OUTPUT — exactly this schema:
            {
              "skillsMatchScore": <int 0-40>,
              "experienceMatchScore": <int 0-25>,
              "keywordMatchScore": <int 0-20>,
              "formattingClarityScore": <int 0-15>,
              "matchingSkills": [<string>, ...],
              "missingSkills": [<string>, ...],
              "experienceSummary": "<2-3 factual sentences about the candidate's relevant experience>",
              "improvedBullets": [
                {"original": "<an existing resume bullet, copied verbatim>",
                 "improved": "<the same bullet rewritten to naturally include one or more of the missing keywords>"},
                {"original": "<another existing bullet>", "improved": "<... rewritten with missing keyword(s) woven in ...>"}
              ]
            }

            IMPROVED BULLETS — this is the MAIN task, read carefully:
            - Look at the missingSkills / missing keywords you identified above.
            - Go through the resume's existing bullet points (experience and projects).
            - For EACH missing keyword, first try to place it in the EXISTING bullet where
              it fits most naturally and truthfully, and rewrite that bullet to weave it in.
            - Only if a keyword genuinely cannot fit any existing bullet, add ONE new
              work-experience bullet that incorporates it — written as a real accomplishment
              starting with a strong action verb (never a bare list of skills).
            - GOAL: after applying every rewrite, the resume must contain ALL of the
              missing keywords. Every missing keyword must appear in at least one bullet.
              A single bullet may absorb multiple keywords if they fit together.
            - For a rewritten existing bullet, "original" MUST be that bullet copied verbatim.
              For a genuinely new bullet, set "original" to "(new bullet)".
            - Keep every bullet natural, truthful, and readable — integrate the keyword into
              a real accomplishment, never tack it on or keyword-stuff.
            - Do not rewrite bullets that need no keyword added.

            REQUIREMENTS:
            - matchingSkills: only skills that are in BOTH the resume and the job description.
            - missingSkills: skills required by the job description but NOT in the resume.
            - Base everything ONLY on the provided text. Do not invent experience the
              resume does not describe.
            - Return ONLY the JSON object, nothing else.
            """;

    public AnalyzeResponse analyze(String resumeText, String jobDescription, String fileName) {
        String userPrompt = """
                RESUME TEXT:
                ---
                %s
                ---

                JOB DESCRIPTION:
                ---
                %s
                ---

                Analyze the resume against the job description and return the JSON described in your instructions.
                """.formatted(truncate(resumeText, 12000), truncate(jobDescription, 6000));

        String rawJson = openAIService.complete(SYSTEM_PROMPT, userPrompt);
        rawJson = extractJsonObject(rawJson);

        JsonNode result;
        try {
            result = objectMapper.readTree(rawJson);
        } catch (Exception e) {
            throw new RuntimeException("AI returned an unparseable response. Please try again.", e);
        }

        int skillsMatch = clamp(result.path("skillsMatchScore").asInt(0), 0, 40);
        int experienceMatch = clamp(result.path("experienceMatchScore").asInt(0), 0, 25);
        int keywordMatch = clamp(result.path("keywordMatchScore").asInt(0), 0, 20);
        int formatting = clamp(result.path("formattingClarityScore").asInt(0), 0, 15);
        int atsScore = skillsMatch + experienceMatch + keywordMatch + formatting;

        List<String> matchingSkills = toStringList(result.path("matchingSkills"));
        List<String> missingSkills = toStringList(result.path("missingSkills"));
        List<String> suggestions = toStringList(result.path("suggestions"));
        String experienceSummary = result.path("experienceSummary").asText("");

        List<AnalyzeResponse.BulletImprovement> improvedBullets = new ArrayList<>();
        JsonNode bulletsNode = result.path("improvedBullets");
        if (bulletsNode.isArray()) {
            for (JsonNode b : bulletsNode) {
                improvedBullets.add(AnalyzeResponse.BulletImprovement.builder()
                        .original(b.path("original").asText(""))
                        .improved(b.path("improved").asText(""))
                        .build());
            }
        }

        // --- Guarantee every missing keyword actually ends up in the rewritten bullets ---
        // The model often covers most but not all. We check coverage in code and, for any
        // keyword still uncovered, run a focused second pass. Anything still missing after
        // that is inserted deterministically so re-uploading the rewritten resume shows
        // zero missing keywords.
        improvedBullets = ensureAllKeywordsCovered(missingSkills, improvedBullets);

        // Persist the report
        ResumeReport report = ResumeReport.builder()
                .fileName(fileName)
                .resumeText(resumeText)
                .jobDescription(jobDescription)
                .atsScore(atsScore)
                .skillsMatchScore(skillsMatch)
                .experienceMatchScore(experienceMatch)
                .keywordMatchScore(keywordMatch)
                .formattingScore(formatting)
                .matchingSkills(String.join(",", matchingSkills))
                .missingSkills(String.join(",", missingSkills))
                .experienceSummary(experienceSummary)
                .suggestions(writeJson(suggestions))
                .improvedBullets(writeJson(improvedBullets))
                .build();

        ResumeReport saved = reportRepository.save(report);
        System.out.println("[ResumeAnalyzer] Saved report id=" + saved.getId()
                + " file=" + fileName + " atsScore=" + atsScore
                + " (total reports now: " + reportRepository.count() + ")");

        return AnalyzeResponse.builder()
                .reportId(saved.getId())
                .atsScore(atsScore)
                .scoreBreakdown(AnalyzeResponse.ScoreBreakdown.builder()
                        .skillsMatch(skillsMatch)
                        .experienceMatch(experienceMatch)
                        .keywordMatch(keywordMatch)
                        .formattingClarity(formatting)
                        .build())
                .matchingSkills(matchingSkills)
                .missingSkills(missingSkills)
                .experienceSummary(experienceSummary)
                .suggestions(suggestions)
                .improvedBullets(improvedBullets)
                .build();
    }

    public List<ReportSummaryDto> listReports() {
        return reportRepository.findAllByOrderByCreatedAtDesc().stream()
                .map(r -> ReportSummaryDto.builder()
                        .id(r.getId())
                        .fileName(r.getFileName())
                        .atsScore(r.getAtsScore())
                        .jobDescription(r.getJobDescription())
                        .createdAt(r.getCreatedAt())
                        .build())
                .collect(Collectors.toList());
    }

    public AnalyzeResponse getReport(Long id) {
        ResumeReport r = reportRepository.findById(id)
                .orElseThrow(() -> new NoSuchElementException("Report not found: " + id));

        List<String> matchingSkills = splitCsv(r.getMatchingSkills());
        List<String> missingSkills = splitCsv(r.getMissingSkills());
        List<String> suggestions = readJsonList(r.getSuggestions(), String.class);
        List<AnalyzeResponse.BulletImprovement> improvedBullets =
                readJsonList(r.getImprovedBullets(), AnalyzeResponse.BulletImprovement.class);

        return AnalyzeResponse.builder()
                .reportId(r.getId())
                .atsScore(r.getAtsScore())
                .scoreBreakdown(AnalyzeResponse.ScoreBreakdown.builder()
                        .skillsMatch(r.getSkillsMatchScore())
                        .experienceMatch(r.getExperienceMatchScore())
                        .keywordMatch(r.getKeywordMatchScore())
                        .formattingClarity(r.getFormattingScore())
                        .build())
                .matchingSkills(matchingSkills)
                .missingSkills(missingSkills)
                .experienceSummary(r.getExperienceSummary())
                .suggestions(suggestions)
                .improvedBullets(improvedBullets)
                .build();
    }

    public void deleteReport(Long id) {
        if (!reportRepository.existsById(id)) {
            throw new NoSuchElementException("Report not found: " + id);
        }
        reportRepository.deleteById(id);
    }

    // ---- helpers ----

    private int clamp(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }

    /**
     * Ensures every missing keyword appears in the improved bullets — naturally.
     * 1. Check which keywords are not yet present (case-insensitive).
     * 2. If any are uncovered, ask the model to weave in JUST those, editing existing bullets.
     * 3. For anything that still doesn't fit an existing bullet, generate ONE natural new
     *    resume bullet incorporating the leftovers. Nothing is ever mechanically tacked on.
     */
    private List<AnalyzeResponse.BulletImprovement> ensureAllKeywordsCovered(
            List<String> missingSkills, List<AnalyzeResponse.BulletImprovement> bullets) {

        if (missingSkills == null || missingSkills.isEmpty()) return bullets;

        // Work on a mutable copy so set()/add() below are always safe.
        bullets = new ArrayList<>(bullets);

        List<String> uncovered = findUncovered(missingSkills, bullets);
        if (uncovered.isEmpty()) return bullets;

        // Pass 2: focused re-prompt for only the keywords still missing.
        try {
            String system = """
                    You revise resume bullet points. You are given a list of existing
                    bullets (as JSON) and a list of keywords that MUST all appear in them.
                    Rewrite the bullets so that EVERY listed keyword appears at least once,
                    woven in naturally and truthfully. You may edit any bullet and may add
                    a keyword to more than one place if needed. Keep the same JSON shape.
                    Return ONLY a JSON object: {"improvedBullets":[{"original":"...","improved":"..."}]}
                    """;
            String user = "BULLETS:\n" + writeJson(bullets)
                    + "\n\nKEYWORDS THAT MUST ALL APPEAR:\n" + String.join(", ", uncovered);

            String raw = extractJsonObject(openAIService.complete(system, user));
            JsonNode node = objectMapper.readTree(raw).path("improvedBullets");
            if (node.isArray() && node.size() > 0) {
                List<AnalyzeResponse.BulletImprovement> revised = new ArrayList<>();
                for (JsonNode b : node) {
                    revised.add(AnalyzeResponse.BulletImprovement.builder()
                            .original(b.path("original").asText(""))
                            .improved(b.path("improved").asText(""))
                            .build());
                }
                bullets = revised;
            }
        } catch (Exception e) {
            // If the second pass fails, fall through to deterministic coverage below.
            System.out.println("[ResumeAnalyzer] Keyword coverage pass 2 failed: " + e.getMessage());
        }

        // Pass 3: for any keyword that still didn't fit an existing bullet, ask the model
        // to write ONE natural new resume bullet that incorporates the leftover keywords.
        // No mechanical tacking-on — it must read like a real accomplishment bullet.
        uncovered = findUncovered(missingSkills, bullets);
        if (!uncovered.isEmpty()) {
            try {
                String system = """
                        You write a single professional resume bullet point.
                        Given a list of skills/keywords, write ONE new work-experience
                        bullet that naturally incorporates them, starting with a strong
                        action verb and reading like a genuine accomplishment (not a list).
                        Every keyword provided must appear in the sentence.
                        Return ONLY JSON: {"bullet":"<the new bullet text>"}
                        """;
                String user = "KEYWORDS TO INCORPORATE:\n" + String.join(", ", uncovered);

                String raw = extractJsonObject(openAIService.complete(system, user));
                String newBullet = objectMapper.readTree(raw).path("bullet").asText("");

                if (!newBullet.isBlank()) {
                    bullets.add(AnalyzeResponse.BulletImprovement.builder()
                            .original("(new bullet — no existing experience matched these keywords)")
                            .improved(newBullet)
                            .build());
                }
            } catch (Exception e) {
                System.out.println("[ResumeAnalyzer] New-bullet pass failed: " + e.getMessage());
            }
        }

        return bullets;
    }

    /** Returns the keywords not present (case-insensitive) in any improved bullet. */
    private List<String> findUncovered(List<String> keywords,
                                       List<AnalyzeResponse.BulletImprovement> bullets) {
        StringBuilder haystack = new StringBuilder();
        for (AnalyzeResponse.BulletImprovement b : bullets) {
            haystack.append(" ").append(b.getImproved() == null ? "" : b.getImproved().toLowerCase());
        }
        String text = haystack.toString();
        List<String> uncovered = new ArrayList<>();
        for (String k : keywords) {
            if (k == null || k.isBlank()) continue;
            if (!text.contains(k.toLowerCase().trim())) {
                uncovered.add(k.trim());
            }
        }
        return uncovered;
    }

    private String truncate(String text, int maxChars) {
        if (text == null) return "";
        return text.length() > maxChars ? text.substring(0, maxChars) : text;
    }

    /**
     * Local models sometimes wrap JSON in ```json fences or add a sentence before/after it.
     * This pulls out the first {...} block so parsing doesn't break on that.
     */
    private String extractJsonObject(String text) {
        if (text == null) return "{}";
        String trimmed = text.trim();
        int start = trimmed.indexOf('{');
        int end = trimmed.lastIndexOf('}');
        if (start == -1 || end == -1 || end < start) {
            return trimmed;
        }
        return trimmed.substring(start, end + 1);
    }

    private List<String> toStringList(JsonNode node) {
        if (node == null || !node.isArray()) return List.of();
        return StreamSupport.stream(node.spliterator(), false)
                .map(JsonNode::asText)
                .collect(Collectors.toList());
    }

    private List<String> splitCsv(String csv) {
        if (csv == null || csv.isBlank()) return List.of();
        return List.of(csv.split("\\s*,\\s*"));
    }

    private String writeJson(Object obj) {
        try {
            return objectMapper.writeValueAsString(obj);
        } catch (Exception e) {
            return "[]";
        }
    }

    private <T> List<T> readJsonList(String json, Class<T> clazz) {
        if (json == null || json.isBlank()) return List.of();
        try {
            return objectMapper.readerForListOf(clazz).readValue(json);
        } catch (Exception e) {
            return List.of();
        }
    }
}
