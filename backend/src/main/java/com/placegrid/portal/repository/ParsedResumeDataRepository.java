package com.placegrid.portal.repository;

import com.placegrid.portal.domain.entity.ParsedResumeData;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface ParsedResumeDataRepository extends JpaRepository<ParsedResumeData, Long> {
    Optional<ParsedResumeData> findByResumeId(Long resumeId);
}
