package com.resumeanalyzer.model;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Entity
@Table(name = "resume_reports")
@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ResumeReport {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String fileName;

    // NOTE: no @Lob here. On PostgreSQL, @Lob on a String makes Hibernate use a
    // streamed large-object (oid), which fails on read with "Unable to access lob
    // stream". columnDefinition = "TEXT" already gives unlimited-length storage,
    // which is what we actually want.
    @Column(columnDefinition = "TEXT")
    private String resumeText;

    @Column(columnDefinition = "TEXT")
    private String jobDescription;

    private Integer atsScore;
    private Integer skillsMatchScore;
    private Integer experienceMatchScore;
    private Integer keywordMatchScore;
    private Integer formattingScore;

    @Column(columnDefinition = "TEXT")
    private String matchingSkills; // comma-separated

    @Column(columnDefinition = "TEXT")
    private String missingSkills; // comma-separated

    @Column(columnDefinition = "TEXT")
    private String experienceSummary;

    @Column(columnDefinition = "TEXT")
    private String suggestions; // JSON array string

    @Column(columnDefinition = "TEXT")
    private String improvedBullets; // JSON array string of {original, improved}

    @Column(updatable = false)
    private LocalDateTime createdAt;

    @PrePersist
    public void prePersist() {
        this.createdAt = LocalDateTime.now();
    }
}
