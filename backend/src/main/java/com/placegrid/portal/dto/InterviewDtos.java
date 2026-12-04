package com.placegrid.portal.dto;

import com.placegrid.portal.domain.enums.InterviewMode;
import com.placegrid.portal.domain.enums.InterviewRoundType;
import com.placegrid.portal.domain.enums.InterviewStatus;
import com.placegrid.portal.domain.enums.Recommendation;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.time.Instant;
import java.util.List;

public final class InterviewDtos {
    private InterviewDtos() {}

    public record ScheduleInterviewRequest(
            @NotNull Long applicationId,
            @Min(1) @Max(10) Integer roundNumber,
            @NotNull InterviewRoundType roundType,
            @NotBlank String interviewerName,
            @NotBlank @Email String interviewerEmail,
            @NotNull Instant scheduledStart,
            @NotNull Instant scheduledEnd,
            @NotNull InterviewMode mode,
            @NotBlank String meetingLinkOrVenue,
            String notes
    ) {}

    public record BatchScheduleRequest(
            @NotNull Long jobId,
            @NotEmpty List<Long> applicationIds,
            @Min(1) @Max(10) Integer roundNumber,
            @NotNull InterviewRoundType roundType,
            @NotBlank String interviewerName,
            @NotBlank @Email String interviewerEmail,
            @NotNull Instant windowStart,
            @Min(15) @Max(240) int durationMinutes,
            @Min(0) @Max(120) int bufferMinutes,
            @NotNull InterviewMode mode,
            @NotBlank String meetingLinkOrVenue,
            String notes
    ) {}

    public record RescheduleInterviewRequest(
            @NotNull Instant scheduledStart,
            @NotNull Instant scheduledEnd,
            String interviewerName,
            String interviewerEmail,
            InterviewMode mode,
            String meetingLinkOrVenue,
            @NotBlank String reason
    ) {}

    public record CandidateConfirmRequest(
            String note
    ) {}

    public record CancelInterviewRequest(
            @NotBlank String reason
    ) {}

    public record SubmitFeedbackRequest(
            @Min(1) @Max(5) int technicalRating,
            @Min(1) @Max(5) int communicationRating,
            @Min(1) @Max(5) int problemSolvingRating,
            @NotNull Recommendation overallRecommendation,
            @NotBlank String comments,
            boolean advanceToOffer,
            boolean rejectApplication
    ) {}

    public record FeedbackResponse(
            Long id,
            int technicalRating,
            int communicationRating,
            int problemSolvingRating,
            Recommendation overallRecommendation,
            String comments,
            String submittedBy,
            Instant submittedAt
    ) {}

    public record InterviewResponse(
            Long id,
            Long applicationId,
            Long jobId,
            String jobTitle,
            String companyName,
            Long candidateId,
            String candidateName,
            String candidateEmail,
            int roundNumber,
            InterviewRoundType roundType,
            String interviewerName,
            String interviewerEmail,
            Instant scheduledStart,
            Instant scheduledEnd,
            InterviewMode mode,
            String meetingLinkOrVenue,
            InterviewStatus status,
            String candidateResponseNote,
            String rescheduleReason,
            String notes,
            FeedbackResponse feedback,
            Instant createdAt,
            Instant updatedAt
    ) {}

    public record SlotWindow(
            Instant start,
            Instant end
    ) {}

    public record ConflictSummary(
            Long interviewId,
            String conflictWith,
            String details,
            Instant scheduledStart,
            Instant scheduledEnd
    ) {}

    public record AvailabilityResponse(
            boolean available,
            List<ConflictSummary> conflicts,
            List<SlotWindow> suggestedSlots
    ) {}
}
