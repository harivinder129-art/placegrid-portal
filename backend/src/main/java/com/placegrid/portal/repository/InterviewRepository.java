package com.placegrid.portal.repository;

import com.placegrid.portal.domain.entity.Interview;
import com.placegrid.portal.domain.enums.InterviewStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.Collection;
import java.util.List;

public interface InterviewRepository extends JpaRepository<Interview, Long> {

    List<Interview> findByApplicationCandidateIdOrderByScheduledStartAsc(Long candidateId);

    List<Interview> findByApplicationJobIdOrderByScheduledStartAsc(Long jobId);

    List<Interview> findByApplicationJobRecruiterIdOrderByScheduledStartAsc(Long recruiterId);

    List<Interview> findByApplicationIdOrderByRoundNumberAscScheduledStartAsc(Long applicationId);

    List<Interview> findAllByOrderByScheduledStartAsc();

    long countByStatusIn(Collection<InterviewStatus> statuses);

    @Query("""
            SELECT i FROM Interview i
            WHERE i.application.candidate.id = :candidateId
              AND i.status IN :activeStatuses
              AND i.scheduledStart < :endTime
              AND i.scheduledEnd > :startTime
              AND (:excludeId IS NULL OR i.id <> :excludeId)
            ORDER BY i.scheduledStart ASC
            """)
    List<Interview> findCandidateOverlaps(
            @Param("candidateId") Long candidateId,
            @Param("activeStatuses") Collection<InterviewStatus> activeStatuses,
            @Param("startTime") Instant startTime,
            @Param("endTime") Instant endTime,
            @Param("excludeId") Long excludeId
    );

    @Query("""
            SELECT i FROM Interview i
            WHERE LOWER(i.interviewerEmail) = LOWER(:interviewerEmail)
              AND i.status IN :activeStatuses
              AND i.scheduledStart < :endTime
              AND i.scheduledEnd > :startTime
              AND (:excludeId IS NULL OR i.id <> :excludeId)
            ORDER BY i.scheduledStart ASC
            """)
    List<Interview> findInterviewerOverlaps(
            @Param("interviewerEmail") String interviewerEmail,
            @Param("activeStatuses") Collection<InterviewStatus> activeStatuses,
            @Param("startTime") Instant startTime,
            @Param("endTime") Instant endTime,
            @Param("excludeId") Long excludeId
    );

    @Query("""
            SELECT i FROM Interview i
            WHERE i.mode = com.placegrid.portal.domain.enums.InterviewMode.ONSITE
              AND LOWER(i.meetingLinkOrVenue) = LOWER(:venue)
              AND i.status IN :activeStatuses
              AND i.scheduledStart < :endTime
              AND i.scheduledEnd > :startTime
              AND (:excludeId IS NULL OR i.id <> :excludeId)
            ORDER BY i.scheduledStart ASC
            """)
    List<Interview> findVenueOverlaps(
            @Param("venue") String venue,
            @Param("activeStatuses") Collection<InterviewStatus> activeStatuses,
            @Param("startTime") Instant startTime,
            @Param("endTime") Instant endTime,
            @Param("excludeId") Long excludeId
    );
}
