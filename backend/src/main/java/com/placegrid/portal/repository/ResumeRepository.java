package com.placegrid.portal.repository;

import com.placegrid.portal.domain.entity.Resume;
import com.placegrid.portal.domain.enums.ParseStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ResumeRepository extends JpaRepository<Resume, Long> {
    List<Resume> findByCandidateIdOrderByUploadedAtDesc(Long candidateId);
    Optional<Resume> findByIdAndCandidateUserId(Long id, Long userId);
    long countByParseStatus(ParseStatus status);
}
