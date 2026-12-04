package com.placegrid.portal.service;

import com.placegrid.portal.domain.entity.CandidateProfile;
import com.placegrid.portal.domain.entity.RecruiterProfile;
import com.placegrid.portal.domain.entity.User;
import com.placegrid.portal.domain.enums.PlacementStatus;
import com.placegrid.portal.domain.enums.UserRole;
import com.placegrid.portal.dto.AuthDtos;
import com.placegrid.portal.exception.BadRequestException;
import com.placegrid.portal.exception.ConflictException;
import com.placegrid.portal.exception.ResourceNotFoundException;
import com.placegrid.portal.repository.CandidateProfileRepository;
import com.placegrid.portal.repository.RecruiterProfileRepository;
import com.placegrid.portal.repository.UserRepository;
import com.placegrid.portal.security.JwtService;
import com.placegrid.portal.security.SecurityUser;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.Map;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final CandidateProfileRepository candidateProfileRepository;
    private final RecruiterProfileRepository recruiterProfileRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;
    private final AuditService auditService;

    public AuthService(
            UserRepository userRepository,
            CandidateProfileRepository candidateProfileRepository,
            RecruiterProfileRepository recruiterProfileRepository,
            PasswordEncoder passwordEncoder,
            AuthenticationManager authenticationManager,
            JwtService jwtService,
            AuditService auditService
    ) {
        this.userRepository = userRepository;
        this.candidateProfileRepository = candidateProfileRepository;
        this.recruiterProfileRepository = recruiterProfileRepository;
        this.passwordEncoder = passwordEncoder;
        this.authenticationManager = authenticationManager;
        this.jwtService = jwtService;
        this.auditService = auditService;
    }

    @Transactional
    public AuthDtos.AuthResponse register(AuthDtos.RegisterRequest request) {
        if (request.role() == UserRole.PLACEMENT_ADMIN) {
            throw new BadRequestException("Self-registration as PLACEMENT_ADMIN is not permitted");
        }
        String normalizedEmail = request.email().trim().toLowerCase();
        if (userRepository.existsByEmailIgnoreCase(normalizedEmail)) {
            throw new ConflictException("An account with this email already exists");
        }
        if (request.role() == UserRole.RECRUITER && (request.companyName() == null || request.companyName().isBlank())) {
            throw new BadRequestException("Company name is required for recruiter registration");
        }

        User user = new User();
        user.setFullName(request.fullName().trim());
        user.setEmail(normalizedEmail);
        user.setPasswordHash(passwordEncoder.encode(request.password()));
        user.setRole(request.role());
        user.setActive(true);
        user = userRepository.save(user);

        if (request.role() == UserRole.CANDIDATE) {
            CandidateProfile profile = new CandidateProfile();
            profile.setUser(user);
            profile.setDepartment(blankToNull(request.department()));
            profile.setDegree(blankToNull(request.degree()));
            profile.setGraduationYear(request.graduationYear());
            profile.setYearsOfExperience(BigDecimal.ZERO);
            profile.setSkillsJson("[]");
            profile.setPlacementStatus(PlacementStatus.AVAILABLE);
            candidateProfileRepository.save(profile);
        } else {
            RecruiterProfile recruiter = new RecruiterProfile();
            recruiter.setUser(user);
            recruiter.setCompanyName(request.companyName().trim());
            recruiter.setIndustry(blankToNull(request.industry()));
            recruiter.setDesignation(blankToNull(request.designation()));
            recruiter.setVerified(true);
            recruiterProfileRepository.save(recruiter);
        }

        auditService.log(user, "USER_REGISTERED", "USER", user.getId(), Map.of("role", user.getRole().name()));
        return new AuthDtos.AuthResponse(jwtService.generateToken(user), buildUserInfo(user));
    }

    @Transactional(readOnly = true)
    public AuthDtos.AuthResponse login(AuthDtos.LoginRequest request) {
        String email = request.email().trim().toLowerCase();
        authenticationManager.authenticate(new UsernamePasswordAuthenticationToken(email, request.password()));
        User user = userRepository.findByEmailIgnoreCase(email)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        return new AuthDtos.AuthResponse(jwtService.generateToken(user), buildUserInfo(user));
    }

    @Transactional(readOnly = true)
    public AuthDtos.UserInfo currentUser(SecurityUser principal) {
        User user = userRepository.findById(principal.getId())
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        return buildUserInfo(user);
    }

    public AuthDtos.UserInfo buildUserInfo(User user) {
        Long candidateId = null;
        Long recruiterId = null;
        String companyName = null;
        if (user.getRole() == UserRole.CANDIDATE) {
            candidateId = candidateProfileRepository.findByUserId(user.getId())
                    .map(CandidateProfile::getId)
                    .orElse(null);
        } else if (user.getRole() == UserRole.RECRUITER) {
            RecruiterProfile rp = recruiterProfileRepository.findByUserId(user.getId()).orElse(null);
            if (rp != null) {
                recruiterId = rp.getId();
                companyName = rp.getCompanyName();
            }
        }
        return new AuthDtos.UserInfo(
                user.getId(),
                user.getEmail(),
                user.getFullName(),
                user.getRole(),
                candidateId,
                recruiterId,
                companyName
        );
    }

    private String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
