package com.placegrid.portal.service;

import com.placegrid.portal.domain.entity.CandidateProfile;
import com.placegrid.portal.domain.entity.Interview;
import com.placegrid.portal.domain.entity.InterviewFeedback;
import com.placegrid.portal.domain.entity.JobApplication;
import com.placegrid.portal.domain.entity.JobPosting;
import com.placegrid.portal.domain.entity.RecruiterProfile;
import com.placegrid.portal.domain.enums.ApplicationStatus;
import com.placegrid.portal.domain.enums.InterviewMode;
import com.placegrid.portal.domain.enums.InterviewStatus;
import com.placegrid.portal.domain.enums.PlacementStatus;
import com.placegrid.portal.domain.enums.UserRole;
import com.placegrid.portal.dto.InterviewDtos;
import com.placegrid.portal.exception.BadRequestException;
import com.placegrid.portal.exception.ConflictException;
import com.placegrid.portal.exception.ForbiddenException;
import com.placegrid.portal.exception.ResourceNotFoundException;
import com.placegrid.portal.repository.CandidateProfileRepository;
import com.placegrid.portal.repository.InterviewFeedbackRepository;
import com.placegrid.portal.repository.InterviewRepository;
import com.placegrid.portal.repository.JobApplicationRepository;
import com.placegrid.portal.repository.RecruiterProfileRepository;
import com.placegrid.portal.security.SecurityUser;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Service
public class InterviewSchedulingService {

    private static final Set<InterviewStatus> ACTIVE_STATUSES = EnumSet.of(
            InterviewStatus.SCHEDULED,
            InterviewStatus.CONFIRMED,
            InterviewStatus.RESCHEDULED
    );

    private final InterviewRepository interviewRepository;
    private final InterviewFeedbackRepository feedbackRepository;
    private final JobApplicationRepository applicationRepository;
    private final CandidateProfileRepository candidateProfileRepository;
    private final RecruiterProfileRepository recruiterProfileRepository;
    private final JobService jobService;
    private final AuditService auditService;

    public InterviewSchedulingService(
            InterviewRepository interviewRepository,
            InterviewFeedbackRepository feedbackRepository,
            JobApplicationRepository applicationRepository,
            CandidateProfileRepository candidateProfileRepository,
            RecruiterProfileRepository recruiterProfileRepository,
            JobService jobService,
            AuditService auditService
    ) {
        this.interviewRepository = interviewRepository;
        this.feedbackRepository = feedbackRepository;
        this.applicationRepository = applicationRepository;
        this.candidateProfileRepository = candidateProfileRepository;
        this.recruiterProfileRepository = recruiterProfileRepository;
        this.jobService = jobService;
        this.auditService = auditService;
    }

    @Transactional
    public InterviewDtos.InterviewResponse scheduleInterview(
            SecurityUser principal,
            InterviewDtos.ScheduleInterviewRequest request
    ) {
        validateTimeWindow(request.scheduledStart(), request.scheduledEnd());
        JobApplication application = applicationRepository.findById(request.applicationId())
                .orElseThrow(() -> new ResourceNotFoundException("Job application not found"));
        jobService.ensureJobOwnerOrAdmin(principal, application.getJob());

        if (application.getStatus() == ApplicationStatus.REJECTED
                || application.getStatus() == ApplicationStatus.WITHDRAWN) {
            throw new BadRequestException("Cannot schedule interview for a rejected or withdrawn application");
        }

        ensureNoConflicts(
                application.getCandidate().getId(),
                request.interviewerEmail(),
                request.mode(),
                request.meetingLinkOrVenue(),
                request.scheduledStart(),
                request.scheduledEnd(),
                null
        );

        int roundNum = request.roundNumber() != null
                ? request.roundNumber()
                : interviewRepository.findByApplicationIdOrderByRoundNumberAscScheduledStartAsc(application.getId()).size() + 1;

        Interview interview = new Interview();
        interview.setApplication(application);
        interview.setRoundNumber(roundNum);
        interview.setRoundType(request.roundType());
        interview.setInterviewerName(request.interviewerName().trim());
        interview.setInterviewerEmail(request.interviewerEmail().trim().toLowerCase());
        interview.setScheduledStart(request.scheduledStart());
        interview.setScheduledEnd(request.scheduledEnd());
        interview.setMode(request.mode());
        interview.setMeetingLinkOrVenue(request.meetingLinkOrVenue().trim());
        interview.setStatus(InterviewStatus.SCHEDULED);
        interview.setNotes(request.notes());

        Interview saved = interviewRepository.save(interview);

        application.setStatus(ApplicationStatus.INTERVIEWING);
        if (application.getCandidate().getPlacementStatus() == PlacementStatus.AVAILABLE) {
            application.getCandidate().setPlacementStatus(PlacementStatus.INTERVIEWING);
        }
        applicationRepository.save(application);

        auditService.log(principal.getId(), principal.getEmail(), "INTERVIEW_SCHEDULED", "INTERVIEW", saved.getId(),
                Map.of("applicationId", application.getId(), "start", saved.getScheduledStart().toString()));
        return toResponse(saved);
    }

    @Transactional
    public List<InterviewDtos.InterviewResponse> batchSchedule(
            SecurityUser principal,
            InterviewDtos.BatchScheduleRequest request
    ) {
        JobPosting job = jobService.requireJob(request.jobId());
        jobService.ensureJobOwnerOrAdmin(principal, job);

        List<InterviewDtos.InterviewResponse> scheduled = new ArrayList<>();
        Instant cursor = request.windowStart();

        for (Long appId : request.applicationIds()) {
            Instant slotEnd = cursor.plus(Duration.ofMinutes(request.durationMinutes()));
            InterviewDtos.ScheduleInterviewRequest single = new InterviewDtos.ScheduleInterviewRequest(
                    appId,
                    request.roundNumber(),
                    request.roundType(),
                    request.interviewerName(),
                    request.interviewerEmail(),
                    cursor,
                    slotEnd,
                    request.mode(),
                    request.meetingLinkOrVenue(),
                    request.notes()
            );
            InterviewDtos.InterviewResponse response = scheduleInterview(principal, single);
            if (!response.jobId().equals(job.getId())) {
                throw new BadRequestException("Application " + appId + " does not belong to job " + job.getId());
            }
            scheduled.add(response);
            cursor = slotEnd.plus(Duration.ofMinutes(request.bufferMinutes()));
        }
        return scheduled;
    }

    @Transactional(readOnly = true)
    public InterviewDtos.AvailabilityResponse checkAvailability(
            Long applicationId,
            String interviewerEmail,
            InterviewMode mode,
            String venue,
            Instant start,
            Instant end,
            Long excludeInterviewId
    ) {
        validateTimeWindow(start, end);
        JobApplication application = applicationRepository.findById(applicationId)
                .orElseThrow(() -> new ResourceNotFoundException("Application not found"));

        List<InterviewDtos.ConflictSummary> conflicts = detectConflicts(
                application.getCandidate().getId(),
                interviewerEmail,
                mode,
                venue,
                start,
                end,
                excludeInterviewId
        );
        List<InterviewDtos.SlotWindow> suggestions = conflicts.isEmpty()
                ? List.of()
                : suggestAlternativeSlots(
                        application.getCandidate().getId(),
                        interviewerEmail,
                        mode,
                        venue,
                        start,
                        Duration.between(start, end),
                        excludeInterviewId
                );
        return new InterviewDtos.AvailabilityResponse(conflicts.isEmpty(), conflicts, suggestions);
    }

    @Transactional
    public InterviewDtos.InterviewResponse reschedule(
            SecurityUser principal,
            Long interviewId,
            InterviewDtos.RescheduleInterviewRequest request
    ) {
        validateTimeWindow(request.scheduledStart(), request.scheduledEnd());
        Interview interview = requireInterview(interviewId);
        jobService.ensureJobOwnerOrAdmin(principal, interview.getApplication().getJob());

        if (interview.getStatus() == InterviewStatus.COMPLETED || interview.getStatus() == InterviewStatus.CANCELLED) {
            throw new BadRequestException("Completed or cancelled interviews cannot be rescheduled");
        }

        String nextInterviewerEmail = request.interviewerEmail() != null && !request.interviewerEmail().isBlank()
                ? request.interviewerEmail().trim().toLowerCase()
                : interview.getInterviewerEmail();
        InterviewMode nextMode = request.mode() != null ? request.mode() : interview.getMode();
        String nextVenue = request.meetingLinkOrVenue() != null && !request.meetingLinkOrVenue().isBlank()
                ? request.meetingLinkOrVenue().trim()
                : interview.getMeetingLinkOrVenue();

        ensureNoConflicts(
                interview.getApplication().getCandidate().getId(),
                nextInterviewerEmail,
                nextMode,
                nextVenue,
                request.scheduledStart(),
                request.scheduledEnd(),
                interview.getId()
        );

        interview.setScheduledStart(request.scheduledStart());
        interview.setScheduledEnd(request.scheduledEnd());
        if (request.interviewerName() != null && !request.interviewerName().isBlank()) {
            interview.setInterviewerName(request.interviewerName().trim());
        }
        interview.setInterviewerEmail(nextInterviewerEmail);
        interview.setMode(nextMode);
        interview.setMeetingLinkOrVenue(nextVenue);
        interview.setRescheduleReason(request.reason().trim());
        interview.setStatus(InterviewStatus.RESCHEDULED);

        Interview saved = interviewRepository.save(interview);
        auditService.log(principal.getId(), principal.getEmail(), "INTERVIEW_RESCHEDULED", "INTERVIEW", saved.getId(),
                Map.of("reason", saved.getRescheduleReason(), "newStart", saved.getScheduledStart().toString()));
        return toResponse(saved);
    }

    @Transactional
    public InterviewDtos.InterviewResponse confirmByCandidate(
            SecurityUser principal,
            Long interviewId,
            InterviewDtos.CandidateConfirmRequest request
    ) {
        Interview interview = requireInterview(interviewId);
        if (!interview.getApplication().getCandidate().getUser().getId().equals(principal.getId())) {
            throw new ForbiddenException("Only the invited candidate can confirm this interview");
        }
        if (!ACTIVE_STATUSES.contains(interview.getStatus())) {
            throw new BadRequestException("Only active scheduled interviews can be confirmed");
        }
        interview.setStatus(InterviewStatus.CONFIRMED);
        if (request != null && request.note() != null && !request.note().isBlank()) {
            interview.setCandidateResponseNote(request.note().trim());
        }
        Interview saved = interviewRepository.save(interview);
        auditService.log(principal.getId(), principal.getEmail(), "INTERVIEW_CONFIRMED", "INTERVIEW", saved.getId(), null);
        return toResponse(saved);
    }

    @Transactional
    public InterviewDtos.InterviewResponse cancel(
            SecurityUser principal,
            Long interviewId,
            InterviewDtos.CancelInterviewRequest request
    ) {
        Interview interview = requireInterview(interviewId);
        jobService.ensureJobOwnerOrAdmin(principal, interview.getApplication().getJob());
        if (interview.getStatus() == InterviewStatus.COMPLETED) {
            throw new BadRequestException("Completed interviews cannot be cancelled");
        }
        interview.setStatus(InterviewStatus.CANCELLED);
        interview.setRescheduleReason(request.reason().trim());
        Interview saved = interviewRepository.save(interview);
        auditService.log(principal.getId(), principal.getEmail(), "INTERVIEW_CANCELLED", "INTERVIEW", saved.getId(),
                Map.of("reason", request.reason()));
        return toResponse(saved);
    }

    @Transactional
    public InterviewDtos.InterviewResponse submitFeedback(
            SecurityUser principal,
            Long interviewId,
            InterviewDtos.SubmitFeedbackRequest request
    ) {
        Interview interview = requireInterview(interviewId);
        jobService.ensureJobOwnerOrAdmin(principal, interview.getApplication().getJob());
        if (interview.getStatus() == InterviewStatus.CANCELLED) {
            throw new BadRequestException("Cannot submit feedback for a cancelled interview");
        }

        InterviewFeedback feedback = feedbackRepository.findByInterviewId(interview.getId())
                .orElseGet(InterviewFeedback::new);
        feedback.setInterview(interview);
        feedback.setTechnicalRating(request.technicalRating());
        feedback.setCommunicationRating(request.communicationRating());
        feedback.setProblemSolvingRating(request.problemSolvingRating());
        feedback.setOverallRecommendation(request.overallRecommendation());
        feedback.setComments(request.comments().trim());
        feedback.setSubmittedBy(principal.getEmail());
        feedback = feedbackRepository.save(feedback);

        interview.setFeedback(feedback);
        interview.setStatus(InterviewStatus.COMPLETED);
        Interview saved = interviewRepository.save(interview);

        JobApplication application = interview.getApplication();
        if (request.advanceToOffer()) {
            application.setStatus(ApplicationStatus.OFFERED);
            applicationRepository.save(application);
        } else if (request.rejectApplication()) {
            application.setStatus(ApplicationStatus.REJECTED);
            applicationRepository.save(application);
        }

        auditService.log(principal.getId(), principal.getEmail(), "INTERVIEW_FEEDBACK_SUBMITTED", "INTERVIEW", saved.getId(),
                Map.of("recommendation", request.overallRecommendation().name()));
        return toResponse(saved);
    }

    @Transactional(readOnly = true)
    public List<InterviewDtos.InterviewResponse> getMyInterviews(SecurityUser principal) {
        CandidateProfile candidate = candidateProfileRepository.findByUserId(principal.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Candidate profile not found"));
        return interviewRepository.findByApplicationCandidateIdOrderByScheduledStartAsc(candidate.getId()).stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<InterviewDtos.InterviewResponse> getRecruiterOrAdminInterviews(SecurityUser principal) {
        if (principal.getRole() == UserRole.PLACEMENT_ADMIN) {
            return interviewRepository.findAllByOrderByScheduledStartAsc().stream()
                    .map(this::toResponse)
                    .toList();
        }
        RecruiterProfile recruiter = recruiterProfileRepository.findByUserId(principal.getId())
                .orElseThrow(() -> new ResourceNotFoundException("Recruiter profile not found"));
        return interviewRepository.findByApplicationJobRecruiterIdOrderByScheduledStartAsc(recruiter.getId()).stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<InterviewDtos.InterviewResponse> getJobInterviews(SecurityUser principal, Long jobId) {
        JobPosting job = jobService.requireJob(jobId);
        jobService.ensureJobOwnerOrAdmin(principal, job);
        return interviewRepository.findByApplicationJobIdOrderByScheduledStartAsc(jobId).stream()
                .map(this::toResponse)
                .toList();
    }

    private void ensureNoConflicts(
            Long candidateId,
            String interviewerEmail,
            InterviewMode mode,
            String venue,
            Instant start,
            Instant end,
            Long excludeInterviewId
    ) {
        List<InterviewDtos.ConflictSummary> conflicts = detectConflicts(
                candidateId, interviewerEmail, mode, venue, start, end, excludeInterviewId
        );
        if (!conflicts.isEmpty()) {
            List<InterviewDtos.SlotWindow> suggestions = suggestAlternativeSlots(
                    candidateId, interviewerEmail, mode, venue, start, Duration.between(start, end), excludeInterviewId
            );
            throw new ConflictException(
                    "Scheduling conflict detected for the requested interview slot",
                    Map.of("conflicts", conflicts, "suggestedSlots", suggestions)
            );
        }
    }

    private List<InterviewDtos.ConflictSummary> detectConflicts(
            Long candidateId,
            String interviewerEmail,
            InterviewMode mode,
            String venue,
            Instant start,
            Instant end,
            Long excludeInterviewId
    ) {
        List<InterviewDtos.ConflictSummary> conflicts = new ArrayList<>();

        for (Interview i : interviewRepository.findCandidateOverlaps(candidateId, ACTIVE_STATUSES, start, end, excludeInterviewId)) {
            conflicts.add(new InterviewDtos.ConflictSummary(
                    i.getId(),
                    "CANDIDATE",
                    "Candidate already has " + i.getRoundType() + " with " + i.getApplication().getJob().getCompanyName(),
                    i.getScheduledStart(),
                    i.getScheduledEnd()
            ));
        }

        if (interviewerEmail != null && !interviewerEmail.isBlank()) {
            for (Interview i : interviewRepository.findInterviewerOverlaps(interviewerEmail, ACTIVE_STATUSES, start, end, excludeInterviewId)) {
                conflicts.add(new InterviewDtos.ConflictSummary(
                        i.getId(),
                        "INTERVIEWER",
                        "Interviewer " + i.getInterviewerEmail() + " is booked with " + i.getApplication().getCandidate().getUser().getFullName(),
                        i.getScheduledStart(),
                        i.getScheduledEnd()
                ));
            }
        }

        if (mode == InterviewMode.ONSITE && venue != null && !venue.isBlank()) {
            for (Interview i : interviewRepository.findVenueOverlaps(venue, ACTIVE_STATUSES, start, end, excludeInterviewId)) {
                conflicts.add(new InterviewDtos.ConflictSummary(
                        i.getId(),
                        "VENUE",
                        "Onsite room '" + i.getMeetingLinkOrVenue() + "' is already reserved",
                        i.getScheduledStart(),
                        i.getScheduledEnd()
                ));
            }
        }
        return conflicts;
    }

    private List<InterviewDtos.SlotWindow> suggestAlternativeSlots(
            Long candidateId,
            String interviewerEmail,
            InterviewMode mode,
            String venue,
            Instant requestedStart,
            Duration duration,
            Long excludeInterviewId
    ) {
        List<InterviewDtos.SlotWindow> suggestions = new ArrayList<>();
        Instant probe = requestedStart.plus(Duration.ofMinutes(30));
        int attempts = 0;

        while (suggestions.size() < 3 && attempts < 96) {
            attempts++;
            ZonedDateTime zdt = probe.atZone(ZoneOffset.UTC);
            int hour = zdt.getHour();
            if (hour < 9) {
                probe = zdt.withHour(9).withMinute(0).withSecond(0).withNano(0).toInstant();
            } else if (hour >= 18) {
                probe = zdt.plusDays(1).withHour(9).withMinute(0).withSecond(0).withNano(0).toInstant();
            }
            Instant probeEnd = probe.plus(duration);
            if (detectConflicts(candidateId, interviewerEmail, mode, venue, probe, probeEnd, excludeInterviewId).isEmpty()) {
                suggestions.add(new InterviewDtos.SlotWindow(probe, probeEnd));
                probe = probeEnd.plus(Duration.ofMinutes(15));
            } else {
                probe = probe.plus(Duration.ofMinutes(30));
            }
        }
        return suggestions;
    }

    private void validateTimeWindow(Instant start, Instant end) {
        if (start == null || end == null || !end.isAfter(start)) {
            throw new BadRequestException("Interview end time must be strictly after start time");
        }
        long minutes = Duration.between(start, end).toMinutes();
        if (minutes < 15 || minutes > 300) {
            throw new BadRequestException("Interview duration must be between 15 and 300 minutes");
        }
    }

    private Interview requireInterview(Long interviewId) {
        return interviewRepository.findById(interviewId)
                .orElseThrow(() -> new ResourceNotFoundException("Interview not found"));
    }

    public InterviewDtos.InterviewResponse toResponse(Interview i) {
        InterviewDtos.FeedbackResponse feedbackDto = null;
        if (i.getFeedback() != null) {
            InterviewFeedback f = i.getFeedback();
            feedbackDto = new InterviewDtos.FeedbackResponse(
                    f.getId(),
                    f.getTechnicalRating(),
                    f.getCommunicationRating(),
                    f.getProblemSolvingRating(),
                    f.getOverallRecommendation(),
                    f.getComments(),
                    f.getSubmittedBy(),
                    f.getSubmittedAt()
            );
        }
        JobApplication app = i.getApplication();
        return new InterviewDtos.InterviewResponse(
                i.getId(),
                app.getId(),
                app.getJob().getId(),
                app.getJob().getTitle(),
                app.getJob().getCompanyName(),
                app.getCandidate().getId(),
                app.getCandidate().getUser().getFullName(),
                app.getCandidate().getUser().getEmail(),
                i.getRoundNumber(),
                i.getRoundType(),
                i.getInterviewerName(),
                i.getInterviewerEmail(),
                i.getScheduledStart(),
                i.getScheduledEnd(),
                i.getMode(),
                i.getMeetingLinkOrVenue(),
                i.getStatus(),
                i.getCandidateResponseNote(),
                i.getRescheduleReason(),
                i.getNotes(),
                feedbackDto,
                i.getCreatedAt(),
                i.getUpdatedAt()
        );
    }
}
