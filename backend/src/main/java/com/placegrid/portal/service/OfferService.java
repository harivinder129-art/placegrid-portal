package com.placegrid.portal.service;

import com.placegrid.portal.domain.entity.CandidateProfile;
import com.placegrid.portal.domain.entity.JobApplication;
import com.placegrid.portal.domain.entity.PlacementOffer;
import com.placegrid.portal.domain.entity.RecruiterProfile;
import com.placegrid.portal.domain.enums.ApplicationStatus;
import com.placegrid.portal.domain.enums.OfferStatus;
import com.placegrid.portal.domain.enums.PlacementStatus;
import com.placegrid.portal.domain.enums.UserRole;
import com.placegrid.portal.dto.OfferDtos;
import com.placegrid.portal.exception.BadRequestException;
import com.placegrid.portal.exception.ConflictException;
import com.placegrid.portal.exception.ForbiddenException;
import com.placegrid.portal.exception.ResourceNotFoundException;
import com.placegrid.portal.repository.CandidateProfileRepository;
import com.placegrid.portal.repository.JobApplicationRepository;
import com.placegrid.portal.repository.PlacementOfferRepository;
import com.placegrid.portal.repository.RecruiterProfileRepository;
import com.placegrid.portal.security.SecurityUser;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.Map;

@Service
public class OfferService {

    private final PlacementOfferRepository offerRepository;
    private final JobApplicationRepository applicationRepository;
    private final CandidateProfileRepository candidateProfileRepository;
    private final RecruiterProfileRepository recruiterProfileRepository;
    private final JobService jobService;
    private final AuditService auditService;

    public OfferService(
            PlacementOfferRepository offerRepository,
            JobApplicationRepository applicationRepository,
            CandidateProfileRepository candidateProfileRepository,
            RecruiterProfileRepository recruiterProfileRepository,
            JobService jobService,
            AuditService auditService
    ) {
        this.offerRepository = offerRepository;
        this.applicationRepository = applicationRepository;
        this.candidateProfileRepository = candidateProfileRepository;
        this.recruiterProfileRepository = recruiterProfileRepository;
        this.jobService = jobService;
        this.auditService = auditService;
    }

    @Transactional
    public OfferDtos.OfferResponse extendOffer(SecurityUser principal, OfferDtos.ExtendOfferRequest request) {
        JobApplication application = applicationRepository.findById(request.applicationId())
                .orElseThrow(() -> new ResourceNotFoundException("Application not found"));
        jobService.ensureJobOwnerOrAdmin(principal, application.getJob());

        if (application.getStatus() == ApplicationStatus.REJECTED
                || application.getStatus() == ApplicationStatus.WITHDRAWN) {
            throw new BadRequestException("Cannot extend an offer on a rejected or withdrawn application");
        }
        if (offerRepository.findByApplicationId(application.getId()).isPresent()) {
            throw new ConflictException("An offer has already been extended for this application");
        }

        PlacementOffer offer = new PlacementOffer();
        offer.setApplication(application);
        offer.setOfferedCtcLpa(request.offeredCtcLpa());
        offer.setRoleTitle(request.roleTitle().trim());
        offer.setJoiningDate(request.joiningDate());
        offer.setOfferExpiresAt(request.offerExpiresAt());
        offer.setStatus(OfferStatus.EXTENDED);
        offer.setNotes(request.notes());

        PlacementOffer saved = offerRepository.save(offer);
        application.setStatus(ApplicationStatus.OFFERED);
        applicationRepository.save(application);

        auditService.log(principal.getId(), principal.getEmail(), "OFFER_EXTENDED", "PLACEMENT_OFFER", saved.getId(),
                Map.of("applicationId", application.getId(), "ctcLpa", saved.getOfferedCtcLpa()));
        return toResponse(saved);
    }

    @Transactional
    public OfferDtos.OfferResponse respondToOffer(
            SecurityUser principal,
            Long offerId,
            OfferDtos.RespondOfferRequest request
    ) {
        PlacementOffer offer = offerRepository.findById(offerId)
                .orElseThrow(() -> new ResourceNotFoundException("Offer not found"));
        JobApplication application = offer.getApplication();

        if (!application.getCandidate().getUser().getId().equals(principal.getId())) {
            throw new ForbiddenException("Only the offered candidate can respond to this offer");
        }
        if (offer.getStatus() != OfferStatus.EXTENDED) {
            throw new BadRequestException("Offer has already been responded to or revoked");
        }

        offer.setRespondedAt(Instant.now());
        if (request.notes() != null && !request.notes().isBlank()) {
            offer.setNotes(request.notes().trim());
        }

        if (request.decision() == OfferDtos.OfferDecision.ACCEPT) {
            offer.setStatus(OfferStatus.ACCEPTED);
            application.setStatus(ApplicationStatus.HIRED);
            application.getCandidate().setPlacementStatus(PlacementStatus.PLACED);
        } else {
            offer.setStatus(OfferStatus.DECLINED);
            application.setStatus(ApplicationStatus.REJECTED);
        }
        applicationRepository.save(application);
        PlacementOffer saved = offerRepository.save(offer);

        auditService.log(principal.getId(), principal.getEmail(), "OFFER_" + saved.getStatus().name(),
                "PLACEMENT_OFFER", saved.getId(), null);
        return toResponse(saved);
    }

    @Transactional(readOnly = true)
    public List<OfferDtos.OfferResponse> getMyOffers(SecurityUser principal) {
        CandidateProfile candidate = candidateProfileRepository.findByUserId(principal.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Candidate profile not found"));
        return offerRepository.findByApplicationCandidateIdOrderByExtendedAtDesc(candidate.getId()).stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<OfferDtos.OfferResponse> getRecruiterOrAdminOffers(SecurityUser principal) {
        if (principal.getRole() == UserRole.PLACEMENT_ADMIN) {
            return offerRepository.findAllByOrderByExtendedAtDesc().stream()
                    .map(this::toResponse)
                    .toList();
        }
        RecruiterProfile recruiter = recruiterProfileRepository.findByUserId(principal.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Recruiter profile not found"));
        return offerRepository.findByApplicationJobRecruiterIdOrderByExtendedAtDesc(recruiter.getId()).stream()
                .map(this::toResponse)
                .toList();
    }

    public OfferDtos.OfferResponse toResponse(PlacementOffer o) {
        JobApplication app = o.getApplication();
        return new OfferDtos.OfferResponse(
                o.getId(),
                app.getId(),
                app.getJob().getId(),
                app.getJob().getCompanyName(),
                app.getCandidate().getId(),
                app.getCandidate().getUser().getFullName(),
                app.getCandidate().getUser().getEmail(),
                o.getOfferedCtcLpa(),
                o.getRoleTitle(),
                o.getJoiningDate(),
                o.getOfferExpiresAt(),
                o.getStatus(),
                o.getNotes(),
                o.getExtendedAt(),
                o.getRespondedAt()
        );
    }
}
