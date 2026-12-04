package com.placegrid.portal.service;

import com.placegrid.portal.domain.entity.CandidateProfile;
import com.placegrid.portal.domain.entity.JobPosting;
import com.placegrid.portal.domain.entity.RecruiterProfile;
import com.placegrid.portal.domain.enums.JobStatus;
import com.placegrid.portal.domain.enums.UserRole;
import com.placegrid.portal.dto.JobDtos;
import com.placegrid.portal.exception.ForbiddenException;
import com.placegrid.portal.exception.ResourceNotFoundException;
import com.placegrid.portal.parser.SkillTaxonomy;
import com.placegrid.portal.repository.CandidateProfileRepository;
import com.placegrid.portal.repository.JobApplicationRepository;
import com.placegrid.portal.repository.JobPostingRepository;
import com.placegrid.portal.repository.RecruiterProfileRepository;
import com.placegrid.portal.security.SecurityUser;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.Locale;
import java.util.Map;

@Service
public class JobService {

    private final JobPostingRepository jobPostingRepository;
    private final RecruiterProfileRepository recruiterProfileRepository;
    private final CandidateProfileRepository candidateProfileRepository;
    private final JobApplicationRepository jobApplicationRepository;
    private final JobMatchScoringService matchScoringService;
    private final SkillTaxonomy skillTaxonomy;
    private final JsonCodec jsonCodec;
    private final AuditService auditService;

    public JobService(
            JobPostingRepository jobPostingRepository,
            RecruiterProfileRepository recruiterProfileRepository,
            CandidateProfileRepository candidateProfileRepository,
            JobApplicationRepository jobApplicationRepository,
            JobMatchScoringService matchScoringService,
            SkillTaxonomy skillTaxonomy,
            JsonCodec jsonCodec,
            AuditService auditService
    ) {
        this.jobPostingRepository = jobPostingRepository;
        this.recruiterProfileRepository = recruiterProfileRepository;
        this.candidateProfileRepository = candidateProfileRepository;
        this.jobApplicationRepository = jobApplicationRepository;
        this.matchScoringService = matchScoringService;
        this.skillTaxonomy = skillTaxonomy;
        this.jsonCodec = jsonCodec;
        this.auditService = auditService;
    }

    @Transactional
    public JobDtos.JobResponse createJob(SecurityUser principal, JobDtos.CreateJobRequest request) {
        RecruiterProfile recruiter = resolveRecruiterForWrite(principal);

        JobPosting job = new JobPosting();
        job.setRecruiter(recruiter);
        job.setTitle(request.title().trim());
        String company = (request.companyName() != null && !request.companyName().isBlank())
                ? request.companyName().trim()
                : recruiter.getCompanyName();
        job.setCompanyName(company);
        job.setJobType(request.jobType());
        job.setWorkMode(request.workMode());
        job.setLocation(request.location().trim());
        job.setCtcMinLpa(request.ctcMinLpa());
        job.setCtcMaxLpa(request.ctcMaxLpa());
        job.setMinCgpa(request.minCgpa() != null ? request.minCgpa() : BigDecimal.ZERO);
        job.setMinExperienceYears(request.minExperienceYears() != null ? request.minExperienceYears() : BigDecimal.ZERO);
        job.setEligibleDepartmentsJson(jsonCodec.toJson(cleanList(request.eligibleDepartments())));
        job.setRequiredSkillsJson(jsonCodec.toJson(skillTaxonomy.normalizeAll(cleanList(request.requiredSkills()))));
        job.setPreferredSkillsJson(jsonCodec.toJson(skillTaxonomy.normalizeAll(cleanList(request.preferredSkills()))));
        job.setInterviewRoundsJson(jsonCodec.toJson(
                request.interviewRounds() != null && !request.interviewRounds().isEmpty()
                        ? request.interviewRounds()
                        : List.of("ONLINE_ASSESSMENT", "TECHNICAL", "HR")
        ));
        job.setDescription(request.description().trim());
        job.setApplicationDeadline(request.applicationDeadline());
        job.setStatus(JobStatus.OPEN);

        JobPosting saved = jobPostingRepository.save(job);
        auditService.log(recruiter.getUser(), "JOB_POSTED", "JOB_POSTING", saved.getId(),
                Map.of("title", saved.getTitle(), "company", saved.getCompanyName()));
        return toResponse(saved);
    }

    @Transactional
    public JobDtos.JobResponse updateJob(SecurityUser principal, Long jobId, JobDtos.UpdateJobRequest request) {
        JobPosting job = requireJob(jobId);
        ensureJobOwnerOrAdmin(principal, job);

        if (request.title() != null && !request.title().isBlank()) job.setTitle(request.title().trim());
        if (request.jobType() != null) job.setJobType(request.jobType());
        if (request.workMode() != null) job.setWorkMode(request.workMode());
        if (request.location() != null && !request.location().isBlank()) job.setLocation(request.location().trim());
        if (request.ctcMinLpa() != null) job.setCtcMinLpa(request.ctcMinLpa());
        if (request.ctcMaxLpa() != null) job.setCtcMaxLpa(request.ctcMaxLpa());
        if (request.minCgpa() != null) job.setMinCgpa(request.minCgpa());
        if (request.minExperienceYears() != null) job.setMinExperienceYears(request.minExperienceYears());
        if (request.eligibleDepartments() != null) {
            job.setEligibleDepartmentsJson(jsonCodec.toJson(cleanList(request.eligibleDepartments())));
        }
        if (request.requiredSkills() != null) {
            job.setRequiredSkillsJson(jsonCodec.toJson(skillTaxonomy.normalizeAll(cleanList(request.requiredSkills()))));
        }
        if (request.preferredSkills() != null) {
            job.setPreferredSkillsJson(jsonCodec.toJson(skillTaxonomy.normalizeAll(cleanList(request.preferredSkills()))));
        }
        if (request.interviewRounds() != null) {
            job.setInterviewRoundsJson(jsonCodec.toJson(cleanList(request.interviewRounds())));
        }
        if (request.description() != null && !request.description().isBlank()) {
            job.setDescription(request.description().trim());
        }
        if (request.applicationDeadline() != null) job.setApplicationDeadline(request.applicationDeadline());
        if (request.status() != null) job.setStatus(request.status());

        JobPosting saved = jobPostingRepository.save(job);
        auditService.log(principal.getId(), principal.getEmail(), "JOB_UPDATED", "JOB_POSTING", saved.getId(),
                Map.of("status", saved.getStatus().name()));
        return toResponse(saved);
    }

    @Transactional(readOnly = true)
    public List<JobDtos.JobResponse> listJobs(String status, String search, String jobType, boolean mineOnly, SecurityUser principal) {
        List<JobPosting> raw;
        if (mineOnly && principal != null && principal.getRole() == UserRole.RECRUITER) {
            RecruiterProfile recruiter = recruiterProfileRepository.findByUserId(principal.getId())
                    .orElseThrow(() -> new ResourceNotFoundException("Recruiter profile not found"));
            raw = jobPostingRepository.findByRecruiterIdOrderByCreatedAtDesc(recruiter.getId());
        } else if (status != null && !status.isBlank()) {
            raw = jobPostingRepository.findByStatusOrderByCreatedAtDesc(JobStatus.valueOf(status.trim().toUpperCase(Locale.ROOT)));
        } else {
            raw = jobPostingRepository.findAllByOrderByCreatedAtDesc();
        }

        String q = search == null ? "" : search.trim().toLowerCase(Locale.ROOT);
        String jt = jobType == null ? "" : jobType.trim().toUpperCase(Locale.ROOT);

        return raw.stream()
                .filter(j -> jt.isEmpty() || j.getJobType().name().equals(jt))
                .filter(j -> q.isEmpty()
                        || j.getTitle().toLowerCase(Locale.ROOT).contains(q)
                        || j.getCompanyName().toLowerCase(Locale.ROOT).contains(q)
                        || j.getLocation().toLowerCase(Locale.ROOT).contains(q)
                        || (j.getRequiredSkillsJson() != null && j.getRequiredSkillsJson().toLowerCase(Locale.ROOT).contains(q)))
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public JobDtos.JobResponse getJob(Long jobId) {
        return toResponse(requireJob(jobId));
    }

    @Transactional(readOnly = true)
    public JobDtos.MatchPreviewResponse previewMatch(SecurityUser principal, Long jobId) {
        JobPosting job = requireJob(jobId);
        CandidateProfile candidate = candidateProfileRepository.findByUserId(principal.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Candidate profile not found"));
        JobMatchScoringService.MatchEvaluation eval = matchScoringService.evaluate(candidate, null, job);
        return new JobDtos.MatchPreviewResponse(
                job.getId(),
                job.getTitle(),
                eval.matchScore(),
                eval.eligible(),
                eval.eligibilityNotes(),
                eval.matchedSkills(),
                eval.missingRequiredSkills(),
                eval.matchedPreferredSkills()
        );
    }

    public JobPosting requireJob(Long jobId) {
        return jobPostingRepository.findById(jobId)
                .orElseThrow(() -> new ResourceNotFoundException("Job posting not found"));
    }

    public void ensureJobOwnerOrAdmin(SecurityUser principal, JobPosting job) {
        if (principal.getRole() == UserRole.PLACEMENT_ADMIN) {
            return;
        }
        if (principal.getRole() == UserRole.RECRUITER
                && job.getRecruiter().getUser().getId().equals(principal.getId())) {
            return;
        }
        throw new ForbiddenException("You do not own this job posting");
    }

    private RecruiterProfile resolveRecruiterForWrite(SecurityUser principal) {
        if (principal.getRole() == UserRole.RECRUITER) {
            return recruiterProfileRepository.findByUserId(principal.getId())
                    .orElseThrow(() -> new ResourceNotFoundException("Recruiter profile not found"));
        }
        if (principal.getRole() == UserRole.PLACEMENT_ADMIN) {
            return recruiterProfileRepository.findAll().stream()
                    .findFirst()
                    .orElseThrow(() -> new ResourceNotFoundException("No recruiter profile available to host drive"));
        }
        throw new ForbiddenException("Only recruiters or placement admins can manage job postings");
    }

    public JobDtos.JobResponse toResponse(JobPosting job) {
        return new JobDtos.JobResponse(
                job.getId(),
                job.getRecruiter().getId(),
                job.getRecruiter().getUser().getFullName(),
                job.getTitle(),
                job.getCompanyName(),
                job.getJobType(),
                job.getWorkMode(),
                job.getLocation(),
                job.getCtcMinLpa(),
                job.getCtcMaxLpa(),
                job.getMinCgpa(),
                job.getMinExperienceYears(),
                jsonCodec.toStringList(job.getEligibleDepartmentsJson()),
                jsonCodec.toStringList(job.getRequiredSkillsJson()),
                jsonCodec.toStringList(job.getPreferredSkillsJson()),
                jsonCodec.toStringList(job.getInterviewRoundsJson()),
                job.getDescription(),
                job.getApplicationDeadline(),
                job.getStatus(),
                jobApplicationRepository.countByJobId(job.getId()),
                job.getCreatedAt()
        );
    }

    private List<String> cleanList(List<String> input) {
        return input == null ? List.of() : input.stream().filter(s -> s != null && !s.isBlank()).map(String::trim).toList();
    }
}
