package com.placegrid.portal.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;

public final class AnalyticsDtos {
    private AnalyticsDtos() {}

    public record OverviewResponse(
            long totalCandidates,
            long placedCandidates,
            double placementRatePercent,
            long totalResumesParsed,
            double averageParseConfidence,
            long openJobs,
            long totalApplications,
            long activeInterviews,
            long completedInterviews,
            long offersExtended,
            long offersAccepted,
            BigDecimal averageOfferedCtcLpa,
            BigDecimal highestOfferedCtcLpa,
            Map<String, Long> applicationsByStatus,
            List<DepartmentPlacementStat> departmentStats,
            List<SkillDemandStat> topSkills
    ) {}

    public record DepartmentPlacementStat(
            String department,
            long totalCandidates,
            long placedCandidates
    ) {}

    public record SkillDemandStat(
            String skill,
            long candidateCount,
            long jobDemandCount
    ) {}

    public record AuditLogResponse(
            Long id,
            String actorEmail,
            String action,
            String entityType,
            Long entityId,
            String detailsJson,
            Instant createdAt
    ) {}
}
