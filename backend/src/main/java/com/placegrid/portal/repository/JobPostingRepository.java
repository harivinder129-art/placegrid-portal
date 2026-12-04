package com.placegrid.portal.repository;

import com.placegrid.portal.domain.entity.JobPosting;
import com.placegrid.portal.domain.enums.JobStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface JobPostingRepository extends JpaRepository<JobPosting, Long> {
    List<JobPosting> findAllByOrderByCreatedAtDesc();
    List<JobPosting> findByStatusOrderByCreatedAtDesc(JobStatus status);
    List<JobPosting> findByRecruiterIdOrderByCreatedAtDesc(Long recruiterId);
    long countByStatus(JobStatus status);
}
