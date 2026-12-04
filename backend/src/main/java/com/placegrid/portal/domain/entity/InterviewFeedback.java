package com.placegrid.portal.domain.entity;

import com.placegrid.portal.domain.enums.Recommendation;
import jakarta.persistence.*;

import java.time.Instant;

@Entity
@Table(name = "interview_feedback")
public class InterviewFeedback {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "interview_id", nullable = false, unique = true)
    private Interview interview;

    @Column(name = "technical_rating", nullable = false)
    private int technicalRating;

    @Column(name = "communication_rating", nullable = false)
    private int communicationRating;

    @Column(name = "problem_solving_rating", nullable = false)
    private int problemSolvingRating;

    @Enumerated(EnumType.STRING)
    @Column(name = "overall_recommendation", nullable = false, length = 32)
    private Recommendation overallRecommendation;

    @Column(columnDefinition = "LONGTEXT")
    private String comments;

    @Column(name = "submitted_by", nullable = false, length = 190)
    private String submittedBy;

    @Column(name = "submitted_at", nullable = false)
    private Instant submittedAt;

    @PrePersist
    @PreUpdate
    void touch() {
        this.submittedAt = Instant.now();
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Interview getInterview() { return interview; }
    public void setInterview(Interview interview) { this.interview = interview; }
    public int getTechnicalRating() { return technicalRating; }
    public void setTechnicalRating(int technicalRating) { this.technicalRating = technicalRating; }
    public int getCommunicationRating() { return communicationRating; }
    public void setCommunicationRating(int communicationRating) { this.communicationRating = communicationRating; }
    public int getProblemSolvingRating() { return problemSolvingRating; }
    public void setProblemSolvingRating(int problemSolvingRating) { this.problemSolvingRating = problemSolvingRating; }
    public Recommendation getOverallRecommendation() { return overallRecommendation; }
    public void setOverallRecommendation(Recommendation overallRecommendation) { this.overallRecommendation = overallRecommendation; }
    public String getComments() { return comments; }
    public void setComments(String comments) { this.comments = comments; }
    public String getSubmittedBy() { return submittedBy; }
    public void setSubmittedBy(String submittedBy) { this.submittedBy = submittedBy; }
    public Instant getSubmittedAt() { return submittedAt; }
    public void setSubmittedAt(Instant submittedAt) { this.submittedAt = submittedAt; }
}
