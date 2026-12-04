package com.placegrid.portal.service;

import com.placegrid.portal.config.AppProperties;
import com.placegrid.portal.domain.entity.CandidateProfile;
import com.placegrid.portal.domain.entity.ParsedResumeData;
import com.placegrid.portal.domain.entity.Resume;
import com.placegrid.portal.domain.enums.ParseStatus;
import com.placegrid.portal.domain.enums.UserRole;
import com.placegrid.portal.dto.ResumeDtos;
import com.placegrid.portal.exception.BadRequestException;
import com.placegrid.portal.exception.ForbiddenException;
import com.placegrid.portal.exception.ResourceNotFoundException;
import com.placegrid.portal.parser.DocumentTextExtractor;
import com.placegrid.portal.parser.ParsedResumeResult;
import com.placegrid.portal.parser.SkillTaxonomy;
import com.placegrid.portal.parser.StructuredResumeParser;
import com.placegrid.portal.repository.CandidateProfileRepository;
import com.placegrid.portal.repository.JobApplicationRepository;
import com.placegrid.portal.repository.ParsedResumeDataRepository;
import com.placegrid.portal.repository.RecruiterProfileRepository;
import com.placegrid.portal.repository.ResumeRepository;
import com.placegrid.portal.security.SecurityUser;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import tools.jackson.core.type.TypeReference;

import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

@Service
public class ResumeService {

    private final ResumeRepository resumeRepository;
    private final ParsedResumeDataRepository parsedResumeDataRepository;
    private final CandidateProfileRepository candidateProfileRepository;
    private final RecruiterProfileRepository recruiterProfileRepository;
    private final JobApplicationRepository jobApplicationRepository;
    private final DocumentTextExtractor textExtractor;
    private final StructuredResumeParser structuredResumeParser;
    private final SkillTaxonomy skillTaxonomy;
    private final JsonCodec jsonCodec;
    private final AppProperties appProperties;
    private final AuditService auditService;

    public ResumeService(
            ResumeRepository resumeRepository,
            ParsedResumeDataRepository parsedResumeDataRepository,
            CandidateProfileRepository candidateProfileRepository,
            RecruiterProfileRepository recruiterProfileRepository,
            JobApplicationRepository jobApplicationRepository,
            DocumentTextExtractor textExtractor,
            StructuredResumeParser structuredResumeParser,
            SkillTaxonomy skillTaxonomy,
            JsonCodec jsonCodec,
            AppProperties appProperties,
            AuditService auditService
    ) {
        this.resumeRepository = resumeRepository;
        this.parsedResumeDataRepository = parsedResumeDataRepository;
        this.candidateProfileRepository = candidateProfileRepository;
        this.recruiterProfileRepository = recruiterProfileRepository;
        this.jobApplicationRepository = jobApplicationRepository;
        this.textExtractor = textExtractor;
        this.structuredResumeParser = structuredResumeParser;
        this.skillTaxonomy = skillTaxonomy;
        this.jsonCodec = jsonCodec;
        this.appProperties = appProperties;
        this.auditService = auditService;
    }

    @Transactional
    public ResumeDtos.ResumeResponse uploadAndParse(SecurityUser principal, MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BadRequestException("Please select a resume file to upload");
        }
        String originalFilename = sanitizeFilename(file.getOriginalFilename());
        String contentType = file.getContentType() != null ? file.getContentType() : "application/octet-stream";

        byte[] bytes;
        try {
            bytes = file.getBytes();
        } catch (IOException ex) {
            throw new BadRequestException("Unable to read uploaded resume bytes");
        }

        // Extract and parse before persisting file to avoid saving unsupported documents
        String extractedText = textExtractor.extractText(originalFilename, contentType, bytes);
        ParsedResumeResult parsed = structuredResumeParser.parse(extractedText);

        CandidateProfile candidate = candidateProfileRepository.findByUserId(principal.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Candidate profile not found"));

        Path storageDir = Paths.get(appProperties.storage().resumeDir()).toAbsolutePath().normalize();
        String storedFilename = UUID.randomUUID() + "_" + originalFilename;
        Path targetPath = storageDir.resolve(storedFilename);
        try {
            Files.createDirectories(storageDir);
            Files.write(targetPath, bytes);
        } catch (IOException ex) {
            throw new IllegalStateException("Failed to persist uploaded resume to storage", ex);
        }

        Resume resume = new Resume();
        resume.setCandidate(candidate);
        resume.setOriginalFilename(originalFilename);
        resume.setStoredFilename(storedFilename);
        resume.setContentType(contentType);
        resume.setFileSizeBytes(file.getSize());
        resume.setStoragePath(targetPath.toString());
        resume.setParseStatus(ParseStatus.PARSED);
        resume.setParseConfidence(parsed.parseConfidence());
        resume = resumeRepository.save(resume);

        ParsedResumeData data = new ParsedResumeData();
        data.setResume(resume);
        data.setExtractedName(parsed.extractedName());
        data.setExtractedEmail(parsed.extractedEmail());
        data.setExtractedPhone(parsed.extractedPhone());
        data.setLinkedinUrl(parsed.linkedinUrl());
        data.setGithubUrl(parsed.githubUrl());
        data.setPortfolioUrl(parsed.portfolioUrl());
        data.setSummaryText(parsed.summaryText());
        data.setRawText(parsed.rawText());
        data.setSkillsJson(jsonCodec.toJson(parsed.skills()));
        data.setEducationJson(jsonCodec.toJson(parsed.education()));
        data.setExperienceJson(jsonCodec.toJson(parsed.experience()));
        data.setProjectsJson(jsonCodec.toJson(parsed.projects()));
        data.setCertificationsJson(jsonCodec.toJson(parsed.certifications()));
        data.setWarningsJson(jsonCodec.toJson(parsed.warnings()));
        data.setEstimatedExperienceMonths(parsed.estimatedExperienceMonths());
        data.setDetectedCgpa(parsed.detectedCgpa());
        data = parsedResumeDataRepository.save(data);
        resume.setParsedData(data);

        // Automatically enrich candidate profile with parsed signals
        syncCandidateFromParsedData(candidate, parsed, resume.getId());

        auditService.log(candidate.getUser(), "RESUME_PARSED", "RESUME", resume.getId(),
                Map.of("filename", originalFilename, "confidence", parsed.parseConfidence(), "skillCount", parsed.skills().size()));
        return toResponse(resume, candidate.getActiveResumeId());
    }

    @Transactional
    public ResumeDtos.ResumeResponse confirmAndSyncProfile(
            SecurityUser principal,
            Long resumeId,
            ResumeDtos.ConfirmParsedProfileRequest request
    ) {
        Resume resume = resumeRepository.findByIdAndCandidateUserId(resumeId, principal.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Resume not found"));
        CandidateProfile candidate = resume.getCandidate();

        if (request.phone() != null) candidate.setPhone(blankToNull(request.phone()));
        if (request.department() != null) candidate.setDepartment(blankToNull(request.department()));
        if (request.degree() != null) candidate.setDegree(blankToNull(request.degree()));
        if (request.graduationYear() != null) candidate.setGraduationYear(request.graduationYear());
        if (request.cgpa() != null) candidate.setCgpa(request.cgpa());
        if (request.yearsOfExperience() != null) candidate.setYearsOfExperience(request.yearsOfExperience());
        if (request.skills() != null) {
            List<String> normalized = skillTaxonomy.normalizeAll(request.skills());
            candidate.setSkillsJson(jsonCodec.toJson(normalized));
            if (resume.getParsedData() != null) {
                resume.getParsedData().setSkillsJson(jsonCodec.toJson(normalized));
            }
        }
        if (request.linkedinUrl() != null) candidate.setLinkedinUrl(blankToNull(request.linkedinUrl()));
        if (request.githubUrl() != null) candidate.setGithubUrl(blankToNull(request.githubUrl()));
        if (request.portfolioUrl() != null) candidate.setPortfolioUrl(blankToNull(request.portfolioUrl()));
        if (request.headline() != null) candidate.setHeadline(blankToNull(request.headline()));

        candidate.setActiveResumeId(resume.getId());
        candidateProfileRepository.save(candidate);
        auditService.log(candidate.getUser(), "RESUME_PROFILE_CONFIRMED", "RESUME", resume.getId(), null);
        return toResponse(resume, candidate.getActiveResumeId());
    }

    @Transactional
    public ResumeDtos.ResumeResponse activateResume(SecurityUser principal, Long resumeId) {
        Resume resume = resumeRepository.findByIdAndCandidateUserId(resumeId, principal.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Resume not found"));
        CandidateProfile candidate = resume.getCandidate();
        candidate.setActiveResumeId(resume.getId());
        candidateProfileRepository.save(candidate);
        return toResponse(resume, candidate.getActiveResumeId());
    }

    @Transactional(readOnly = true)
    public List<ResumeDtos.ResumeResponse> getMyResumes(SecurityUser principal) {
        CandidateProfile candidate = candidateProfileRepository.findByUserId(principal.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Candidate profile not found"));
        Long activeId = candidate.getActiveResumeId();
        return resumeRepository.findByCandidateIdOrderByUploadedAtDesc(candidate.getId()).stream()
                .map(r -> toResponse(r, activeId))
                .toList();
    }

    @Transactional(readOnly = true)
    public ResumeDtos.ResumeResponse getResume(SecurityUser principal, Long resumeId) {
        Resume resume = requireReadableResume(principal, resumeId);
        return toResponse(resume, resume.getCandidate().getActiveResumeId());
    }

    @Transactional(readOnly = true)
    public ResumeDownload downloadResume(SecurityUser principal, Long resumeId) {
        Resume resume = requireReadableResume(principal, resumeId);
        Path path = Paths.get(resume.getStoragePath());
        if (!Files.exists(path)) {
            throw new ResourceNotFoundException("Resume file not found on storage");
        }
        return new ResumeDownload(new FileSystemResource(path), resume.getOriginalFilename(), resume.getContentType());
    }

    private Resume requireReadableResume(SecurityUser principal, Long resumeId) {
        Resume resume = resumeRepository.findById(resumeId)
                .orElseThrow(() -> new ResourceNotFoundException("Resume not found"));

        if (principal.getRole() == UserRole.PLACEMENT_ADMIN) {
            return resume;
        }
        if (principal.getRole() == UserRole.CANDIDATE
                && resume.getCandidate().getUser().getId().equals(principal.getId())) {
            return resume;
        }
        if (principal.getRole() == UserRole.RECRUITER) {
            Long recruiterId = recruiterProfileRepository.findByUserId(principal.getId())
                    .map(r -> r.getId())
                    .orElse(-1L);
            boolean hasCandidateApplication = jobApplicationRepository.findByJobRecruiterIdOrderByUpdatedAtDesc(recruiterId)
                    .stream()
                    .anyMatch(app -> app.getCandidate().getId().equals(resume.getCandidate().getId()));
            if (hasCandidateApplication) {
                return resume;
            }
        }
        throw new ForbiddenException("You are not authorized to access this resume");
    }

    private void syncCandidateFromParsedData(CandidateProfile candidate, ParsedResumeResult parsed, Long resumeId) {
        candidate.setActiveResumeId(resumeId);
        if (candidate.getPhone() == null && parsed.extractedPhone() != null) {
            candidate.setPhone(parsed.extractedPhone());
        }
        if (candidate.getLinkedinUrl() == null && parsed.linkedinUrl() != null) {
            candidate.setLinkedinUrl(parsed.linkedinUrl());
        }
        if (candidate.getGithubUrl() == null && parsed.githubUrl() != null) {
            candidate.setGithubUrl(parsed.githubUrl());
        }
        if (candidate.getPortfolioUrl() == null && parsed.portfolioUrl() != null) {
            candidate.setPortfolioUrl(parsed.portfolioUrl());
        }
        if (candidate.getCgpa() == null && parsed.detectedCgpa() != null) {
            candidate.setCgpa(parsed.detectedCgpa());
        }
        if ((candidate.getDegree() == null || candidate.getDegree().isBlank()) && !parsed.education().isEmpty()) {
            candidate.setDegree(parsed.education().get(0).degree());
        }
        if (candidate.getYearsOfExperience().compareTo(BigDecimal.ZERO) == 0 && parsed.estimatedExperienceMonths() > 0) {
            BigDecimal years = BigDecimal.valueOf(parsed.estimatedExperienceMonths())
                    .divide(BigDecimal.valueOf(12), 1, RoundingMode.HALF_UP);
            candidate.setYearsOfExperience(years);
        }
        Set<String> mergedSkills = new LinkedHashSet<>(jsonCodec.toStringList(candidate.getSkillsJson()));
        mergedSkills.addAll(parsed.skills());
        candidate.setSkillsJson(jsonCodec.toJson(List.copyOf(mergedSkills)));
        candidateProfileRepository.save(candidate);
    }

    private ResumeDtos.ResumeResponse toResponse(Resume resume, Long activeResumeId) {
        ParsedResumeData p = resume.getParsedData();
        ResumeDtos.ParsedDetails parsedDetails = null;
        if (p != null) {
            String rawPreview = p.getRawText() == null ? ""
                    : (p.getRawText().length() <= 2400 ? p.getRawText() : p.getRawText().substring(0, 2400) + "\n...");
            parsedDetails = new ResumeDtos.ParsedDetails(
                    p.getExtractedName(),
                    p.getExtractedEmail(),
                    p.getExtractedPhone(),
                    p.getLinkedinUrl(),
                    p.getGithubUrl(),
                    p.getPortfolioUrl(),
                    p.getSummaryText(),
                    rawPreview,
                    jsonCodec.toStringList(p.getSkillsJson()),
                    jsonCodec.toList(p.getEducationJson(), new TypeReference<>() {}),
                    jsonCodec.toList(p.getExperienceJson(), new TypeReference<>() {}),
                    jsonCodec.toList(p.getProjectsJson(), new TypeReference<>() {}),
                    jsonCodec.toStringList(p.getCertificationsJson()),
                    jsonCodec.toStringList(p.getWarningsJson()),
                    p.getEstimatedExperienceMonths(),
                    p.getDetectedCgpa(),
                    p.getParsedAt()
            );
        }
        return new ResumeDtos.ResumeResponse(
                resume.getId(),
                resume.getCandidate().getId(),
                resume.getOriginalFilename(),
                resume.getContentType(),
                resume.getFileSizeBytes(),
                resume.getParseStatus(),
                resume.getParseConfidence(),
                resume.getParseError(),
                resume.getUploadedAt(),
                activeResumeId != null && activeResumeId.equals(resume.getId()),
                parsedDetails
        );
    }

    private String sanitizeFilename(String original) {
        String base = (original == null || original.isBlank()) ? "resume.pdf" : Paths.get(original).getFileName().toString();
        return base.replaceAll("[^A-Za-z0-9._\\-]", "_");
    }

    private String blankToNull(String val) {
        return val == null || val.isBlank() ? null : val.trim();
    }

    public record ResumeDownload(Resource resource, String filename, String contentType) {}
}
