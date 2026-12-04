package com.placegrid.portal.repository;

import com.placegrid.portal.domain.entity.JobApplication;
import com.placegrid.portal.domain.enums.ApplicationStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface JobApplicationRepository extends JpaRepository<JobApplication, Long> {
    Optional<JobApplication> findByJobIdAndCandidateId(Long jobId, Long candidateId);
    List<JobApplication> findByCandidateIdOrderByAppliedAtDesc(Long candidateId);
    List<JobApplication> findByJobIdOrderByMatchScoreDescAppliedAtDesc(Long jobId);
    List<JobApplication> findByJobRecruiterIdOrderByUpdatedAtDesc(Long recruiterId);
    long countByStatus(ApplicationStatus status);
    long countByJobId(Long jobId);
}
