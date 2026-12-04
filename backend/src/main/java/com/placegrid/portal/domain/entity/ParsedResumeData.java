package com.placegrid.portal.domain.entity;

import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.Instant;

@Entity
@Table(name = "parsed_resume_data")
public class ParsedResumeData {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "resume_id", nullable = false, unique = true)
    private Resume resume;

    @Column(name = "extracted_name", length = 180)
    private String extractedName;

    @Column(name = "extracted_email", length = 190)
    private String extractedEmail;

    @Column(name = "extracted_phone", length = 60)
    private String extractedPhone;

    @Column(name = "linkedin_url", length = 255)
    private String linkedinUrl;

    @Column(name = "github_url", length = 255)
    private String githubUrl;

    @Column(name = "portfolio_url", length = 255)
    private String portfolioUrl;

    @Column(name = "summary_text", columnDefinition = "LONGTEXT")
    private String summaryText;

    @Column(name = "raw_text", columnDefinition = "LONGTEXT")
    private String rawText;

    @Column(name = "skills_json", columnDefinition = "LONGTEXT")
    private String skillsJson;

    @Column(name = "education_json", columnDefinition = "LONGTEXT")
    private String educationJson;

    @Column(name = "experience_json", columnDefinition = "LONGTEXT")
    private String experienceJson;

    @Column(name = "projects_json", columnDefinition = "LONGTEXT")
    private String projectsJson;

    @Column(name = "certifications_json", columnDefinition = "LONGTEXT")
    private String certificationsJson;

    @Column(name = "warnings_json", columnDefinition = "LONGTEXT")
    private String warningsJson;

    @Column(name = "estimated_experience_months", nullable = false)
    private int estimatedExperienceMonths = 0;

    @Column(name = "detected_cgpa", precision = 4, scale = 2)
    private BigDecimal detectedCgpa;

    @Column(name = "parsed_at", nullable = false)
    private Instant parsedAt;

    @PrePersist
    @PreUpdate
    void touch() {
        this.parsedAt = Instant.now();
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Resume getResume() { return resume; }
    public void setResume(Resume resume) { this.resume = resume; }
    public String getExtractedName() { return extractedName; }
    public void setExtractedName(String extractedName) { this.extractedName = extractedName; }
    public String getExtractedEmail() { return extractedEmail; }
    public void setExtractedEmail(String extractedEmail) { this.extractedEmail = extractedEmail; }
    public String getExtractedPhone() { return extractedPhone; }
    public void setExtractedPhone(String extractedPhone) { this.extractedPhone = extractedPhone; }
    public String getLinkedinUrl() { return linkedinUrl; }
    public void setLinkedinUrl(String linkedinUrl) { this.linkedinUrl = linkedinUrl; }
    public String getGithubUrl() { return githubUrl; }
    public void setGithubUrl(String githubUrl) { this.githubUrl = githubUrl; }
    public String getPortfolioUrl() { return portfolioUrl; }
    public void setPortfolioUrl(String portfolioUrl) { this.portfolioUrl = portfolioUrl; }
    public String getSummaryText() { return summaryText; }
    public void setSummaryText(String summaryText) { this.summaryText = summaryText; }
    public String getRawText() { return rawText; }
    public void setRawText(String rawText) { this.rawText = rawText; }
    public String getSkillsJson() { return skillsJson; }
    public void setSkillsJson(String skillsJson) { this.skillsJson = skillsJson; }
    public String getEducationJson() { return educationJson; }
    public void setEducationJson(String educationJson) { this.educationJson = educationJson; }
    public String getExperienceJson() { return experienceJson; }
    public void setExperienceJson(String experienceJson) { this.experienceJson = experienceJson; }
    public String getProjectsJson() { return projectsJson; }
    public void setProjectsJson(String projectsJson) { this.projectsJson = projectsJson; }
    public String getCertificationsJson() { return certificationsJson; }
    public void setCertificationsJson(String certificationsJson) { this.certificationsJson = certificationsJson; }
    public String getWarningsJson() { return warningsJson; }
    public void setWarningsJson(String warningsJson) { this.warningsJson = warningsJson; }
    public int getEstimatedExperienceMonths() { return estimatedExperienceMonths; }
    public void setEstimatedExperienceMonths(int estimatedExperienceMonths) { this.estimatedExperienceMonths = estimatedExperienceMonths; }
    public BigDecimal getDetectedCgpa() { return detectedCgpa; }
    public void setDetectedCgpa(BigDecimal detectedCgpa) { this.detectedCgpa = detectedCgpa; }
    public Instant getParsedAt() { return parsedAt; }
    public void setParsedAt(Instant parsedAt) { this.parsedAt = parsedAt; }
}
