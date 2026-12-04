package com.placegrid.portal.service;

import com.placegrid.portal.domain.entity.CandidateProfile;
import com.placegrid.portal.domain.entity.JobPosting;
import com.placegrid.portal.domain.entity.PlacementOffer;
import com.placegrid.portal.domain.entity.Resume;
import com.placegrid.portal.domain.enums.ApplicationStatus;
import com.placegrid.portal.domain.enums.InterviewStatus;
import com.placegrid.portal.domain.enums.JobStatus;
import com.placegrid.portal.domain.enums.OfferStatus;
import com.placegrid.portal.domain.enums.ParseStatus;
import com.placegrid.portal.domain.enums.PlacementStatus;
import com.placegrid.portal.dto.AnalyticsDtos;
import com.placegrid.portal.repository.AuditLogRepository;
import com.placegrid.portal.repository.CandidateProfileRepository;
import com.placegrid.portal.repository.InterviewRepository;
import com.placegrid.portal.repository.JobApplicationRepository;
import com.placegrid.portal.repository.JobPostingRepository;
import com.placegrid.portal.repository.PlacementOfferRepository;
import com.placegrid.portal.repository.ResumeRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Service
public class AnalyticsService {

    private final CandidateProfileRepository candidateProfileRepository;
    private final ResumeRepository resumeRepository;
    private final JobPostingRepository jobPostingRepository;
    private final JobApplicationRepository jobApplicationRepository;
    private final InterviewRepository interviewRepository;
    private final PlacementOfferRepository offerRepository;
    private final AuditLogRepository auditLogRepository;
    private final JsonCodec jsonCodec;

    public AnalyticsService(
            CandidateProfileRepository candidateProfileRepository,
            ResumeRepository resumeRepository,
            JobPostingRepository jobPostingRepository,
            JobApplicationRepository jobApplicationRepository,
            InterviewRepository interviewRepository,
            PlacementOfferRepository offerRepository,
            AuditLogRepository auditLogRepository,
            JsonCodec jsonCodec
    ) {
        this.candidateProfileRepository = candidateProfileRepository;
        this.resumeRepository = resumeRepository;
        this.jobPostingRepository = jobPostingRepository;
        this.jobApplicationRepository = jobApplicationRepository;
        this.interviewRepository = interviewRepository;
        this.offerRepository = offerRepository;
        this.auditLogRepository = auditLogRepository;
        this.jsonCodec = jsonCodec;
    }

    @Transactional(readOnly = true)
    public AnalyticsDtos.OverviewResponse getOverview() {
        List<CandidateProfile> candidates = candidateProfileRepository.findAll();
        long totalCandidates = candidates.size();
        long placedCandidates = candidates.stream()
                .filter(c -> c.getPlacementStatus() == PlacementStatus.PLACED)
                .count();
        double placementRate = totalCandidates == 0
                ? 0.0
                : Math.round(((double) placedCandidates / totalCandidates) * 1000.0) / 10.0;

        List<Resume> parsedResumes = resumeRepository.findAll().stream()
                .filter(r -> r.getParseStatus() == ParseStatus.PARSED)
                .toList();
        long totalResumesParsed = parsedResumes.size();
        double avgConfidence = parsedResumes.isEmpty()
                ? 0.0
                : Math.round(parsedResumes.stream().mapToInt(Resume::getParseConfidence).average().orElse(0.0) * 10.0) / 10.0;

        long openJobs = jobPostingRepository.countByStatus(JobStatus.OPEN);
        long totalApplications = jobApplicationRepository.count();

        Set<InterviewStatus> activeSet = EnumSet.of(
                InterviewStatus.SCHEDULED, InterviewStatus.CONFIRMED, InterviewStatus.RESCHEDULED
        );
        long activeInterviews = interviewRepository.countByStatusIn(activeSet);
        long completedInterviews = interviewRepository.countByStatusIn(EnumSet.of(InterviewStatus.COMPLETED));

        List<PlacementOffer> offers = offerRepository.findAll();
        long offersExtended = offers.size();
        long offersAccepted = offers.stream().filter(o -> o.getStatus() == OfferStatus.ACCEPTED).count();

        List<BigDecimal> ctcValues = offers.stream()
                .filter(o -> o.getStatus() == OfferStatus.EXTENDED || o.getStatus() == OfferStatus.ACCEPTED)
                .map(PlacementOffer::getOfferedCtcLpa)
                .toList();

        BigDecimal avgCtc = ctcValues.isEmpty()
                ? BigDecimal.ZERO
                : ctcValues.stream().reduce(BigDecimal.ZERO, BigDecimal::add)
                        .divide(BigDecimal.valueOf(ctcValues.size()), 2, RoundingMode.HALF_UP);
        BigDecimal maxCtc = ctcValues.stream().max(BigDecimal::compareTo).orElse(BigDecimal.ZERO);

        Map<String, Long> byStatus = new LinkedHashMap<>();
        for (ApplicationStatus st : ApplicationStatus.values()) {
            byStatus.put(st.name(), jobApplicationRepository.countByStatus(st));
        }

        // Department stats
        Map<String, long[]> deptAcc = new LinkedHashMap<>();
        for (CandidateProfile c : candidates) {
            String dept = (c.getDepartment() == null || c.getDepartment().isBlank()) ? "Unassigned" : c.getDepartment();
            long[] counts = deptAcc.computeIfAbsent(dept, k -> new long[2]);
            counts[0]++;
            if (c.getPlacementStatus() == PlacementStatus.PLACED) {
                counts[1]++;
            }
        }
        List<AnalyticsDtos.DepartmentPlacementStat> departmentStats = deptAcc.entrySet().stream()
                .map(e -> new AnalyticsDtos.DepartmentPlacementStat(e.getKey(), e.getValue()[0], e.getValue()[1]))
                .toList();

        // Top skill supply vs demand
        Map<String, Long> candidateSkillCount = new HashMap<>();
        for (CandidateProfile c : candidates) {
            for (String s : jsonCodec.toStringList(c.getSkillsJson())) {
                candidateSkillCount.merge(s, 1L, Long::sum);
            }
        }
        Map<String, Long> jobSkillDemand = new HashMap<>();
        for (JobPosting j : jobPostingRepository.findAll()) {
            for (String s : jsonCodec.toStringList(j.getRequiredSkillsJson())) {
                jobSkillDemand.merge(s, 1L, Long::sum);
            }
        }
        Set<String> allSkills = new java.util.HashSet<>();
        allSkills.addAll(candidateSkillCount.keySet());
        allSkills.addAll(jobSkillDemand.keySet());

        List<AnalyticsDtos.SkillDemandStat> topSkills = allSkills.stream()
                .map(s -> new AnalyticsDtos.SkillDemandStat(
                        s,
                        candidateSkillCount.getOrDefault(s, 0L),
                        jobSkillDemand.getOrDefault(s, 0L)
                ))
                .sorted(Comparator.comparingLong(
                        (AnalyticsDtos.SkillDemandStat s) -> s.jobDemandCount() * 2 + s.candidateCount()
                ).reversed())
                .limit(10)
                .toList();

        return new AnalyticsDtos.OverviewResponse(
                totalCandidates,
                placedCandidates,
                placementRate,
                totalResumesParsed,
                avgConfidence,
                openJobs,
                totalApplications,
                activeInterviews,
                completedInterviews,
                offersExtended,
                offersAccepted,
                avgCtc,
                maxCtc,
                byStatus,
                departmentStats,
                topSkills
        );
    }

    @Transactional(readOnly = true)
    public List<AnalyticsDtos.AuditLogResponse> getRecentAuditLogs() {
        return auditLogRepository.findTop100ByOrderByCreatedAtDesc().stream()
                .map(a -> new AnalyticsDtos.AuditLogResponse(
                        a.getId(),
                        a.getActorEmail(),
                        a.getAction(),
                        a.getEntityType(),
                        a.getEntityId(),
                        a.getDetailsJson(),
                        a.getCreatedAt()
                ))
                .toList();
    }
}
