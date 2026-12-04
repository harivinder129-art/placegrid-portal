package com.placegrid.portal.controller;

import com.placegrid.portal.dto.AnalyticsDtos;
import com.placegrid.portal.service.AnalyticsService;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api")
public class AnalyticsController {

    private final AnalyticsService analyticsService;

    public AnalyticsController(AnalyticsService analyticsService) {
        this.analyticsService = analyticsService;
    }

    @GetMapping("/analytics/overview")
    @PreAuthorize("hasAnyRole('RECRUITER', 'PLACEMENT_ADMIN')")
    public ResponseEntity<AnalyticsDtos.OverviewResponse> getOverview() {
        return ResponseEntity.ok(analyticsService.getOverview());
    }

    @GetMapping("/audit-logs")
    @PreAuthorize("hasRole('PLACEMENT_ADMIN')")
    public ResponseEntity<List<AnalyticsDtos.AuditLogResponse>> getAuditLogs() {
        return ResponseEntity.ok(analyticsService.getRecentAuditLogs());
    }
}
