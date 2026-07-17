package com.resumeanalyzer.repository;

import com.resumeanalyzer.model.ResumeReport;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface ResumeReportRepository extends JpaRepository<ResumeReport, Long> {

    List<ResumeReport> findAllByOrderByCreatedAtDesc();
}
