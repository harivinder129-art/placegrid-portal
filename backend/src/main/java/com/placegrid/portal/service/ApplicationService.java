package com.placegrid.portal.service;

import com.placegrid.portal.domain.entity.CandidateProfile;
import com.placegrid.portal.domain.entity.JobApplication;
import com.placegrid.portal.domain.entity.JobPosting;
import com.placegrid.portal.domain.entity.RecruiterProfile;
import com.placegrid.portal.domain.entity.Resume;
import com.placegrid.portal.domain.enums.ApplicationStatus;
import com.placegrid.portal.domain.enums.JobStatus;
import com.placegrid.portal.domain.enums.PlacementStatus;
import com.placegrid.portal.domain.enums.UserRole;
import com.placegrid.portal.dto.ApplicationDtos;
import com.placegrid.portal.exception.BadRequestException;
import com.placegrid.portal.exception.ConflictException;
import com.placegrid.portal.exception.ForbiddenException;
import com.placegrid.portal.exception.ResourceNotFoundException;
import com.placegrid.portal.repository.CandidateProfileRepository;
import com.placegrid.portal.repository.JobApplicationRepository;
import com.placegrid.portal.repository.RecruiterProfileRepository;
import com.placegrid.portal.repository.ResumeRepository;
import com.placegrid.portal.security.SecurityUser;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;

@Service
public class ApplicationService {

    private final JobApplicationRepository jobApplicationRepository;
    private final CandidateProfileRepository candidateProfileRepository;
    private final RecruiterProfileRepository recruiterProfileRepository;
    private final ResumeRepository resumeRepository;
    private final JobService jobService;
    private final JobMatchScoringService matchScoringService;
    private final JsonCodec jsonCodec;
    private final AuditService auditService;

    public ApplicationService(
            JobApplicationRepository jobApplicationRepository,
            CandidateProfileRepository candidateProfileRepository,
            RecruiterProfileRepository recruiterProfileRepository,
            ResumeRepository resumeRepository,
            JobService jobService,
            JobMatchScoringService matchScoringService,
            JsonCodec jsonCodec,
            AuditService auditService
    ) {
        this.jobApplicationRepository = jobApplicationRepository;
        this.candidateProfileRepository = candidateProfileRepository;
        this.recruiterProfileRepository = recruiterProfileRepository;
        this.resumeRepository = resumeRepository;
        this.jobService = jobService;
        this.matchScoringService = matchScoringService;
        this.jsonCodec = jsonCodec;
        this.auditService = auditService;
    }

    @Transactional
    public ApplicationDtos.ApplicationResponse apply(SecurityUser principal, ApplicationDtos.ApplyJobRequest request) {
        CandidateProfile candidate = candidateProfileRepository.findByUserId(principal.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Candidate profile not found"));
        JobPosting job = jobService.requireJob(request.jobId());

        if (job.getStatus() != JobStatus.OPEN) {
            throw new BadRequestException("Applications are closed for this job posting");
        }
        if (jobApplicationRepository.findByJobIdAndCandidateId(job.getId(), candidate.getId()).isPresent()) {
            throw new ConflictException("You have already applied to this position");
        }

        JobMatchScoringService.MatchEvaluation baselineEval = matchScoringService.evaluate(candidate, null, job);
        if (!baselineEval.eligible()) {
            throw new BadRequestException("Eligibility criteria not met: " + baselineEval.eligibilityNotes());
        }

        Resume resume = resolveResume(candidate, request.resumeId());
        List<String> resumeSkills = (resume != null && resume.getParsedData() != null)
                ? jsonCodec.toStringList(resume.getParsedData().getSkillsJson())
                : jsonCodec.toStringList(candidate.getSkillsJson());

        JobMatchScoringService.MatchEvaluation eval = matchScoringService.evaluate(candidate, resumeSkills, job);

        JobApplication app = new JobApplication();
        app.setJob(job);
        app.setCandidate(candidate);
        app.setResume(resume);
        app.setStatus(ApplicationStatus.APPLIED);
        app.setMatchScore(eval.matchScore());
        app.setMatchedSkillsJson(jsonCodec.toJson(eval.matchedSkills()));
        app.setMissingSkillsJson(jsonCodec.toJson(eval.missingRequiredSkills()));
        app.setEligibilityPassed(true);
        app.setEligibilityNotes(eval.eligibilityNotes());

        JobApplication saved = jobApplicationRepository.save(app);
        auditService.log(candidate.getUser(), "APPLICATION_SUBMITTED", "JOB_APPLICATION", saved.getId(),
                Map.of("jobId", job.getId(), "matchScore", eval.matchScore()));
        return toResponse(saved);
    }

    @Transactional(readOnly = true)
    public List<ApplicationDtos.ApplicationResponse> getMyApplications(SecurityUser principal) {
        CandidateProfile candidate = candidateProfileRepository.findByUserId(principal.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Candidate profile not found"));
        return jobApplicationRepository.findByCandidateIdOrderByAppliedAtDesc(candidate.getId()).stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<ApplicationDtos.ApplicationResponse> getApplicationsForJob(SecurityUser principal, Long jobId) {
        JobPosting job = jobService.requireJob(jobId);
        jobService.ensureJobOwnerOrAdmin(principal, job);
        return jobApplicationRepository.findByJobIdOrderByMatchScoreDescAppliedAtDesc(jobId).stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<ApplicationDtos.ApplicationResponse> getRecruiterApplications(SecurityUser principal) {
        if (principal.getRole() == UserRole.PLACEMENT_ADMIN) {
            return jobApplicationRepository.findAll().stream()
                    .map(this::toResponse)
                    .toList();
        }
        RecruiterProfile recruiter = recruiterProfileRepository.findByUserId(principal.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Recruiter profile not found"));
        return jobApplicationRepository.findByJobRecruiterIdOrderByUpdatedAtDesc(recruiter.getId()).stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional
    public ApplicationDtos.ApplicationResponse updateStatus(
            SecurityUser principal,
            Long applicationId,
            ApplicationDtos.UpdateApplicationStatusRequest request
    ) {
        JobApplication app = jobApplicationRepository.findById(applicationId)
                .orElseThrow(() -> new ResourceNotFoundException("Application not found"));

        if (principal.getRole() == UserRole.CANDIDATE) {
            if (!app.getCandidate().getUser().getId().equals(principal.getId())
                    || request.status() != ApplicationStatus.WITHDRAWN) {
                throw new ForbiddenException("Candidates may only withdraw their own applications");
            }
        } else {
            jobService.ensureJobOwnerOrAdmin(principal, app.getJob());
        }

        app.setStatus(request.status());
        if (request.recruiterNotes() != null) {
            app.setRecruiterNotes(request.recruiterNotes().trim());
        }
        if (request.status() == ApplicationStatus.INTERVIEWING
                && app.getCandidate().getPlacementStatus() == PlacementStatus.AVAILABLE) {
            app.getCandidate().setPlacementStatus(PlacementStatus.INTERVIEWING);
        } else if (request.status() == ApplicationStatus.HIRED) {
            app.getCandidate().setPlacementStatus(PlacementStatus.PLACED);
        }

        JobApplication saved = jobApplicationRepository.save(app);
        auditService.log(principal.getId(), principal.getEmail(), "APPLICATION_STATUS_UPDATED", "JOB_APPLICATION",
                saved.getId(), Map.of("status", saved.getStatus().name()));
        return toResponse(saved);
    }

    private Resume resolveResume(CandidateProfile candidate, Long requestedResumeId) {
        if (requestedResumeId != null) {
            return resumeRepository.findByIdAndCandidateUserId(requestedResumeId, candidate.getUser().getId())
                    .orElseThrow(() -> new ResourceNotFoundException("Selected resume not found"));
        }
        if (candidate.getActiveResumeId() != null) {
            return resumeRepository.findById(candidate.getActiveResumeId()).orElse(null);
        }
        List<Resume> candidateResumes = resumeRepository.findByCandidateIdOrderByUploadedAtDesc(candidate.getId());
        if (candidateResumes.isEmpty()) {
            throw new BadRequestException("Please upload a resume before applying to a job drive");
        }
        return candidateResumes.get(0);
    }

    public ApplicationDtos.ApplicationResponse toResponse(JobApplication app) {
        return new ApplicationDtos.ApplicationResponse(
                app.getId(),
                app.getJob().getId(),
                app.getJob().getTitle(),
                app.getJob().getCompanyName(),
                app.getCandidate().getId(),
                app.getCandidate().getUser().getFullName(),
                app.getCandidate().getUser().getEmail(),
                app.getCandidate().getDepartment(),
                app.getCandidate().getCgpa(),
                app.getCandidate().getYearsOfExperience(),
                app.getResume() != null ? app.getResume().getId() : null,
                app.getResume() != null ? app.getResume().getOriginalFilename() : null,
                app.getStatus(),
                app.getMatchScore(),
                jsonCodec.toStringList(app.getMatchedSkillsJson()),
                jsonCodec.toStringList(app.getMissingSkillsJson()),
                app.isEligibilityPassed(),
                app.getEligibilityNotes(),
                app.getRecruiterNotes(),
                app.getAppliedAt(),
                app.getUpdatedAt()
        );
    }
}
