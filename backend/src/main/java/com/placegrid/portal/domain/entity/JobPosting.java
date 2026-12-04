package com.placegrid.portal.domain.entity;

import com.placegrid.portal.domain.enums.JobStatus;
import com.placegrid.portal.domain.enums.JobType;
import com.placegrid.portal.domain.enums.WorkMode;
import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "job_postings")
public class JobPosting {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "recruiter_id", nullable = false)
    private RecruiterProfile recruiter;

    @Column(nullable = false, length = 200)
    private String title;

    @Column(name = "company_name", nullable = false, length = 180)
    private String companyName;

    @Enumerated(EnumType.STRING)
    @Column(name = "job_type", nullable = false, length = 32)
    private JobType jobType;

    @Enumerated(EnumType.STRING)
    @Column(name = "work_mode", nullable = false, length = 32)
    private WorkMode workMode;

    @Column(nullable = false, length = 160)
    private String location;

    @Column(name = "ctc_min_lpa", precision = 6, scale = 2)
    private BigDecimal ctcMinLpa;

    @Column(name = "ctc_max_lpa", precision = 6, scale = 2)
    private BigDecimal ctcMaxLpa;

    @Column(name = "min_cgpa", nullable = false, precision = 4, scale = 2)
    private BigDecimal minCgpa = BigDecimal.ZERO;

    @Column(name = "min_experience_years", nullable = false, precision = 4, scale = 1)
    private BigDecimal minExperienceYears = BigDecimal.ZERO;

    @Column(name = "eligible_departments_json", columnDefinition = "LONGTEXT")
    private String eligibleDepartmentsJson;

    @Column(name = "required_skills_json", columnDefinition = "LONGTEXT")
    private String requiredSkillsJson;

    @Column(name = "preferred_skills_json", columnDefinition = "LONGTEXT")
    private String preferredSkillsJson;

    @Column(name = "interview_rounds_json", columnDefinition = "LONGTEXT")
    private String interviewRoundsJson;

    @Column(nullable = false, columnDefinition = "LONGTEXT")
    private String description;

    @Column(name = "application_deadline")
    private Instant applicationDeadline;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 32)
    private JobStatus status = JobStatus.OPEN;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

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
    public RecruiterProfile getRecruiter() { return recruiter; }
    public void setRecruiter(RecruiterProfile recruiter) { this.recruiter = recruiter; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getCompanyName() { return companyName; }
    public void setCompanyName(String companyName) { this.companyName = companyName; }
    public JobType getJobType() { return jobType; }
    public void setJobType(JobType jobType) { this.jobType = jobType; }
    public WorkMode getWorkMode() { return workMode; }
    public void setWorkMode(WorkMode workMode) { this.workMode = workMode; }
    public String getLocation() { return location; }
    public void setLocation(String location) { this.location = location; }
    public BigDecimal getCtcMinLpa() { return ctcMinLpa; }
    public void setCtcMinLpa(BigDecimal ctcMinLpa) { this.ctcMinLpa = ctcMinLpa; }
    public BigDecimal getCtcMaxLpa() { return ctcMaxLpa; }
    public void setCtcMaxLpa(BigDecimal ctcMaxLpa) { this.ctcMaxLpa = ctcMaxLpa; }
    public BigDecimal getMinCgpa() { return minCgpa; }
    public void setMinCgpa(BigDecimal minCgpa) { this.minCgpa = minCgpa; }
    public BigDecimal getMinExperienceYears() { return minExperienceYears; }
    public void setMinExperienceYears(BigDecimal minExperienceYears) { this.minExperienceYears = minExperienceYears; }
    public String getEligibleDepartmentsJson() { return eligibleDepartmentsJson; }
    public void setEligibleDepartmentsJson(String eligibleDepartmentsJson) { this.eligibleDepartmentsJson = eligibleDepartmentsJson; }
    public String getRequiredSkillsJson() { return requiredSkillsJson; }
    public void setRequiredSkillsJson(String requiredSkillsJson) { this.requiredSkillsJson = requiredSkillsJson; }
    public String getPreferredSkillsJson() { return preferredSkillsJson; }
    public void setPreferredSkillsJson(String preferredSkillsJson) { this.preferredSkillsJson = preferredSkillsJson; }
    public String getInterviewRoundsJson() { return interviewRoundsJson; }
    public void setInterviewRoundsJson(String interviewRoundsJson) { this.interviewRoundsJson = interviewRoundsJson; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public Instant getApplicationDeadline() { return applicationDeadline; }
    public void setApplicationDeadline(Instant applicationDeadline) { this.applicationDeadline = applicationDeadline; }
    public JobStatus getStatus() { return status; }
    public void setStatus(JobStatus status) { this.status = status; }
    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(Instant updatedAt) { this.updatedAt = updatedAt; }
}
