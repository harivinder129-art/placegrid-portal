package com.placegrid.portal.service;

import com.placegrid.portal.domain.entity.CandidateProfile;
import com.placegrid.portal.domain.entity.User;
import com.placegrid.portal.dto.CandidateDtos;
import com.placegrid.portal.exception.ResourceNotFoundException;
import com.placegrid.portal.parser.SkillTaxonomy;
import com.placegrid.portal.repository.CandidateProfileRepository;
import com.placegrid.portal.repository.UserRepository;
import com.placegrid.portal.security.SecurityUser;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Locale;

@Service
public class CandidateService {

    private final CandidateProfileRepository candidateProfileRepository;
    private final UserRepository userRepository;
    private final SkillTaxonomy skillTaxonomy;
    private final JsonCodec jsonCodec;
    private final AuditService auditService;

    public CandidateService(
            CandidateProfileRepository candidateProfileRepository,
            UserRepository userRepository,
            SkillTaxonomy skillTaxonomy,
            JsonCodec jsonCodec,
            AuditService auditService
    ) {
        this.candidateProfileRepository = candidateProfileRepository;
        this.userRepository = userRepository;
        this.skillTaxonomy = skillTaxonomy;
        this.jsonCodec = jsonCodec;
        this.auditService = auditService;
    }

    @Transactional(readOnly = true)
    public CandidateDtos.CandidateProfileResponse getMyProfile(SecurityUser principal) {
        CandidateProfile profile = requireProfileByUserId(principal.getId());
        return toResponse(profile);
    }

    @Transactional
    public CandidateDtos.CandidateProfileResponse updateMyProfile(
            SecurityUser principal,
            CandidateDtos.UpdateCandidateProfileRequest request
    ) {
        CandidateProfile profile = requireProfileByUserId(principal.getId());
        User user = profile.getUser();

        if (request.fullName() != null && !request.fullName().isBlank()) {
            user.setFullName(request.fullName().trim());
            userRepository.save(user);
        }
        if (request.phone() != null) profile.setPhone(blankToNull(request.phone()));
        if (request.department() != null) profile.setDepartment(blankToNull(request.department()));
        if (request.degree() != null) profile.setDegree(blankToNull(request.degree()));
        if (request.graduationYear() != null) profile.setGraduationYear(request.graduationYear());
        if (request.cgpa() != null) profile.setCgpa(request.cgpa());
        if (request.yearsOfExperience() != null) profile.setYearsOfExperience(request.yearsOfExperience());
        if (request.skills() != null) {
            profile.setSkillsJson(jsonCodec.toJson(skillTaxonomy.normalizeAll(request.skills())));
        }
        if (request.headline() != null) profile.setHeadline(blankToNull(request.headline()));
        if (request.linkedinUrl() != null) profile.setLinkedinUrl(blankToNull(request.linkedinUrl()));
        if (request.githubUrl() != null) profile.setGithubUrl(blankToNull(request.githubUrl()));
        if (request.portfolioUrl() != null) profile.setPortfolioUrl(blankToNull(request.portfolioUrl()));
        if (request.location() != null) profile.setLocation(blankToNull(request.location()));

        CandidateProfile saved = candidateProfileRepository.save(profile);
        auditService.log(user, "CANDIDATE_PROFILE_UPDATED", "CANDIDATE_PROFILE", saved.getId(), null);
        return toResponse(saved);
    }

    @Transactional(readOnly = true)
    public List<CandidateDtos.CandidateProfileResponse> listCandidates(String skill, String department, String search) {
        String lowerSkill = skill == null ? "" : skill.trim().toLowerCase(Locale.ROOT);
        String lowerDept = department == null ? "" : department.trim().toLowerCase(Locale.ROOT);
        String lowerSearch = search == null ? "" : search.trim().toLowerCase(Locale.ROOT);

        return candidateProfileRepository.findAllByOrderByUpdatedAtDesc().stream()
                .map(this::toResponse)
                .filter(c -> lowerDept.isEmpty() || (c.department() != null && c.department().toLowerCase(Locale.ROOT).contains(lowerDept)))
                .filter(c -> lowerSkill.isEmpty() || c.skills().stream().anyMatch(s -> s.toLowerCase(Locale.ROOT).contains(lowerSkill)))
                .filter(c -> lowerSearch.isEmpty()
                        || c.fullName().toLowerCase(Locale.ROOT).contains(lowerSearch)
                        || c.email().toLowerCase(Locale.ROOT).contains(lowerSearch)
                        || (c.headline() != null && c.headline().toLowerCase(Locale.ROOT).contains(lowerSearch)))
                .toList();
    }

    @Transactional(readOnly = true)
    public CandidateDtos.CandidateProfileResponse getCandidateById(Long candidateId) {
        CandidateProfile profile = candidateProfileRepository.findById(candidateId)
                .orElseThrow(() -> new ResourceNotFoundException("Candidate profile not found"));
        return toResponse(profile);
    }

    public CandidateProfile requireProfileByUserId(Long userId) {
        return candidateProfileRepository.findByUserId(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Candidate profile not found for user"));
    }

    public CandidateDtos.CandidateProfileResponse toResponse(CandidateProfile p) {
        return new CandidateDtos.CandidateProfileResponse(
                p.getId(),
                p.getUser().getId(),
                p.getUser().getFullName(),
                p.getUser().getEmail(),
                p.getPhone(),
                p.getDepartment(),
                p.getDegree(),
                p.getGraduationYear(),
                p.getCgpa(),
                p.getYearsOfExperience(),
                jsonCodec.toStringList(p.getSkillsJson()),
                p.getHeadline(),
                p.getLinkedinUrl(),
                p.getGithubUrl(),
                p.getPortfolioUrl(),
                p.getLocation(),
                p.getPlacementStatus(),
                p.getActiveResumeId(),
                p.getUpdatedAt()
        );
    }

    private String blankToNull(String val) {
        return val == null || val.isBlank() ? null : val.trim();
    }
}
