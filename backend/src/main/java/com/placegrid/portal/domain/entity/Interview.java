package com.placegrid.portal.domain.entity;

import com.placegrid.portal.domain.enums.InterviewMode;
import com.placegrid.portal.domain.enums.InterviewRoundType;
import com.placegrid.portal.domain.enums.InterviewStatus;
import jakarta.persistence.*;

import java.time.Instant;

@Entity
@Table(name = "interviews")
public class Interview {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "application_id", nullable = false)
    private JobApplication application;

    @Column(name = "round_number", nullable = false)
    private int roundNumber = 1;

    @Enumerated(EnumType.STRING)
    @Column(name = "round_type", nullable = false, length = 40)
    private InterviewRoundType roundType;

    @Column(name = "interviewer_name", nullable = false, length = 160)
    private String interviewerName;

    @Column(name = "interviewer_email", nullable = false, length = 190)
    private String interviewerEmail;

    @Column(name = "scheduled_start", nullable = false)
    private Instant scheduledStart;

    @Column(name = "scheduled_end", nullable = false)
    private Instant scheduledEnd;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 32)
    private InterviewMode mode;

    @Column(name = "meeting_link_or_venue", nullable = false, length = 350)
    private String meetingLinkOrVenue;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 32)
    private InterviewStatus status = InterviewStatus.SCHEDULED;

    @Column(name = "candidate_response_note", length = 500)
    private String candidateResponseNote;

    @Column(name = "reschedule_reason", length = 500)
    private String rescheduleReason;

    @Column(columnDefinition = "LONGTEXT")
    private String notes;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @OneToOne(mappedBy = "interview", cascade = CascadeType.ALL, fetch = FetchType.LAZY)
    private InterviewFeedback feedback;

    @PrePersist
    void onCreate() {
        Instant now = Instant.now();
        this.createdAt = now;
        this.updatedAt = now;
    }

    @PreUpdate
    void onUpdate() {
        this.updatedAt = Instant.now();
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public JobApplication getApplication() { return application; }
    public void setApplication(JobApplication application) { this.application = application; }
    public int getRoundNumber() { return roundNumber; }
    public void setRoundNumber(int roundNumber) { this.roundNumber = roundNumber; }
    public InterviewRoundType getRoundType() { return roundType; }
    public void setRoundType(InterviewRoundType roundType) { this.roundType = roundType; }
    public String getInterviewerName() { return interviewerName; }
    public void setInterviewerName(String interviewerName) { this.interviewerName = interviewerName; }
    public String getInterviewerEmail() { return interviewerEmail; }
    public void setInterviewerEmail(String interviewerEmail) { this.interviewerEmail = interviewerEmail; }
    public Instant getScheduledStart() { return scheduledStart; }
    public void setScheduledStart(Instant scheduledStart) { this.scheduledStart = scheduledStart; }
    public Instant getScheduledEnd() { return scheduledEnd; }
    public void setScheduledEnd(Instant scheduledEnd) { this.scheduledEnd = scheduledEnd; }
    public InterviewMode getMode() { return mode; }
    public void setMode(InterviewMode mode) { this.mode = mode; }
    public String getMeetingLinkOrVenue() { return meetingLinkOrVenue; }
    public void setMeetingLinkOrVenue(String meetingLinkOrVenue) { this.meetingLinkOrVenue = meetingLinkOrVenue; }
    public InterviewStatus getStatus() { return status; }
    public void setStatus(InterviewStatus status) { this.status = status; }
    public String getCandidateResponseNote() { return candidateResponseNote; }
    public void setCandidateResponseNote(String candidateResponseNote) { this.candidateResponseNote = candidateResponseNote; }
    public String getRescheduleReason() { return rescheduleReason; }
    public void setRescheduleReason(String rescheduleReason) { this.rescheduleReason = rescheduleReason; }
    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }
    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(Instant updatedAt) { this.updatedAt = updatedAt; }
    public InterviewFeedback getFeedback() { return feedback; }
    public void setFeedback(InterviewFeedback feedback) { this.feedback = feedback; }
}
