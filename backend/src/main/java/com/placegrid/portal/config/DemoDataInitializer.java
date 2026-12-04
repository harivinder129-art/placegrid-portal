package com.placegrid.portal.config;

import com.placegrid.portal.domain.entity.*;
import com.placegrid.portal.domain.enums.*;
import com.placegrid.portal.parser.ParsedResumeResult;
import com.placegrid.portal.parser.StructuredResumeParser;
import com.placegrid.portal.repository.*;
import com.placegrid.portal.service.JobMatchScoringService;
import com.placegrid.portal.service.JsonCodec;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.io.IOException;
import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.Instant;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;

@Component
@ConditionalOnProperty(name = "app.seed-demo-data", havingValue = "true", matchIfMissing = true)
public class DemoDataInitializer implements ApplicationRunner {

    private final UserRepository userRepository;
    private final CandidateProfileRepository candidateProfileRepository;
    private final RecruiterProfileRepository recruiterProfileRepository;
    private final ResumeRepository resumeRepository;
    private final ParsedResumeDataRepository parsedResumeDataRepository;
    private final JobPostingRepository jobPostingRepository;
    private final JobApplicationRepository jobApplicationRepository;
    private final InterviewRepository interviewRepository;
    private final PlacementOfferRepository offerRepository;
    private final PasswordEncoder passwordEncoder;
    private final StructuredResumeParser structuredResumeParser;
    private final JobMatchScoringService matchScoringService;
    private final JsonCodec jsonCodec;
    private final AppProperties appProperties;

    public DemoDataInitializer(
            UserRepository userRepository,
            CandidateProfileRepository candidateProfileRepository,
            RecruiterProfileRepository recruiterProfileRepository,
            ResumeRepository resumeRepository,
            ParsedResumeDataRepository parsedResumeDataRepository,
            JobPostingRepository jobPostingRepository,
            JobApplicationRepository jobApplicationRepository,
            InterviewRepository interviewRepository,
            PlacementOfferRepository offerRepository,
            PasswordEncoder passwordEncoder,
            StructuredResumeParser structuredResumeParser,
            JobMatchScoringService matchScoringService,
            JsonCodec jsonCodec,
            AppProperties appProperties
    ) {
        this.userRepository = userRepository;
        this.candidateProfileRepository = candidateProfileRepository;
        this.recruiterProfileRepository = recruiterProfileRepository;
        this.resumeRepository = resumeRepository;
        this.parsedResumeDataRepository = parsedResumeDataRepository;
        this.jobPostingRepository = jobPostingRepository;
        this.jobApplicationRepository = jobApplicationRepository;
        this.interviewRepository = interviewRepository;
        this.offerRepository = offerRepository;
        this.passwordEncoder = passwordEncoder;
        this.structuredResumeParser = structuredResumeParser;
        this.matchScoringService = matchScoringService;
        this.jsonCodec = jsonCodec;
        this.appProperties = appProperties;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) throws Exception {
        if (userRepository.count() > 0) {
            return;
        }

        // 1. Placement Officer / Admin
        createUser("Dr. Kavitha Nair", "admin@placegrid.edu", "Admin@123", UserRole.PLACEMENT_ADMIN);

        // 2. Enterprise Recruiters
        User rec1User = createUser("Rohan Mehta", "recruiter@acmetech.io", "Recruiter@123", UserRole.RECRUITER);
        RecruiterProfile rec1 = createRecruiter(rec1User, "Acme Cloud Systems", "Enterprise SaaS", "Lead Technical Recruiter", "https://acmetech.io");

        User rec2User = createUser("Elena Rostova", "talent@finpulse.ai", "Recruiter@123", UserRole.RECRUITER);
        RecruiterProfile rec2 = createRecruiter(rec2User, "FinPulse Analytics", "FinTech & AI", "Staff Talent Partner", "https://finpulse.ai");

        // 3. Candidates with Real Parsed Resumes
        CandidateProfile ananya = createCandidateWithResume(
                "Ananya Sharma",
                "ananya.sharma@campus.edu",
                "Candidate@123",
                "+91-9876543210",
                "Computer Science",
                "B.Tech Computer Science",
                2026,
                new BigDecimal("9.12"),
                new BigDecimal("1.5"),
                "Bengaluru, India",
                "Full-Stack Java & React Engineer | Spring Boot Microservices",
                """
                Ananya Sharma
                ananya.sharma@campus.edu | +91 98765 43210 | linkedin.com/in/ananya-sharma | github.com/ananyasharma

                SUMMARY
                Final-year B.Tech Computer Science engineer specializing in Java, Spring Boot, React, TypeScript, and MySQL distributed systems.

                SKILLS
                Java, Spring Boot, React, TypeScript, MySQL, Docker, Kubernetes, REST APIs, Redis, Git, JUnit

                EDUCATION
                B.Tech Computer Science and Engineering
                National Institute of Technology | 2026 | CGPA: 9.12/10

                EXPERIENCE
                Software Engineering Intern at CloudScale Labs
                May 2025 - Jul 2025
                - Built Spring Boot microservices with MySQL and Redis caching reducing p95 latency by 38%.
                - Shipped React TypeScript observability dashboards with automated CI/CD checks.

                PROJECTS
                Distributed Placement Scheduler
                - Designed conflict-free interview calendar engine using Java 21, Spring Data JPA, and Docker.

                CERTIFICATIONS
                - AWS Certified Cloud Practitioner
                """
        );

        CandidateProfile vikram = createCandidateWithResume(
                "Vikram Desai",
                "vikram.desai@campus.edu",
                "Candidate@123",
                "+91-9822011223",
                "Information Technology",
                "B.Tech Information Technology",
                2026,
                new BigDecimal("8.45"),
                new BigDecimal("1.0"),
                "Pune, India",
                "Backend & Cloud Infrastructure Developer",
                """
                Vikram Desai
                vikram.desai@campus.edu | +91 98220 11223 | github.com/vikramdesai

                SUMMARY
                Backend engineer experienced in Python, FastAPI, Java, PostgreSQL, MySQL, Docker, and AWS.

                SKILLS
                Java, Python, FastAPI, Spring Boot, MySQL, PostgreSQL, Docker, AWS, Linux, Kafka

                EDUCATION
                B.Tech Information Technology
                Pune Institute of Engineering | 2026 | CGPA: 8.45/10

                EXPERIENCE
                Backend Intern - FinLedger
                Jan 2025 - Jun 2025
                - Automated invoice ingestion pipelines using Apache Kafka, MySQL, and Python.

                PROJECTS
                Real-Time Fraud Scoring Engine
                - Built containerized streaming service with Python, Docker, and Redis.
                """
        );

        CandidateProfile priya = createCandidateWithResume(
                "Priya Nair",
                "priya.nair@campus.edu",
                "Candidate@123",
                "+91-9911044556",
                "Data Science",
                "M.Tech Artificial Intelligence",
                2026,
                new BigDecimal("9.34"),
                new BigDecimal("2.0"),
                "Hyderabad, India",
                "Applied ML & Full-Stack Data Engineer",
                """
                Priya Nair
                priya.nair@campus.edu | +91 99110 44556 | linkedin.com/in/priya-nair-ai

                SUMMARY
                M.Tech AI scholar focused on NLP, PyTorch, Python, SQL, and React analytics platforms.

                SKILLS
                Python, PyTorch, Machine Learning, NLP, SQL, MySQL, React, TypeScript, Docker, Pandas

                EDUCATION
                M.Tech Artificial Intelligence
                International Institute of Technology | 2026 | CGPA: 9.34/10

                EXPERIENCE
                ML Research Intern - NeuroSearch
                Jun 2024 - May 2025
                - Trained document extraction pipelines with PyTorch and FastAPI.
                """
        );

        // 4. Job Drives
        JobPosting acmeSde = createJob(
                rec1,
                "Software Engineer — Platform & APIs",
                "Acme Cloud Systems",
                JobType.FULL_TIME,
                WorkMode.HYBRID,
                "Bengaluru",
                new BigDecimal("16.00"),
                new BigDecimal("22.00"),
                new BigDecimal("7.50"),
                new BigDecimal("0.0"),
                List.of("Computer Science", "Information Technology"),
                List.of("Java", "Spring Boot", "React", "MySQL"),
                List.of("Docker", "TypeScript", "Redis"),
                List.of("ONLINE_ASSESSMENT", "TECHNICAL", "SYSTEM_DESIGN", "HR"),
                "Build enterprise cloud placement and orchestration microservices using Java, Spring Boot, MySQL, and modern React TypeScript frontends.",
                Instant.now().plus(30, ChronoUnit.DAYS)
        );

        JobPosting acmeIntern = createJob(
                rec1,
                "Cloud Backend Engineering Intern",
                "Acme Cloud Systems",
                JobType.INTERNSHIP,
                WorkMode.REMOTE,
                "Remote (India)",
                new BigDecimal("8.00"),
                new BigDecimal("10.00"),
                new BigDecimal("7.00"),
                new BigDecimal("0.0"),
                List.of("Computer Science", "Information Technology", "Electronics"),
                List.of("Java", "Spring Boot", "MySQL", "Git"),
                List.of("Docker", "AWS"),
                List.of("TECHNICAL", "HR"),
                "Summer/Pre-placement internship working on high-throughput MySQL data services and automated testing suites.",
                Instant.now().plus(20, ChronoUnit.DAYS)
        );

        JobPosting finPulseAi = createJob(
                rec2,
                "Applied AI & Data Platform Engineer",
                "FinPulse Analytics",
                JobType.FULL_TIME,
                WorkMode.ONSITE,
                "Hyderabad",
                new BigDecimal("20.00"),
                new BigDecimal("26.50"),
                new BigDecimal("8.00"),
                new BigDecimal("0.5"),
                List.of("Computer Science", "Data Science", "Information Technology"),
                List.of("Python", "Machine Learning", "SQL", "Docker"),
                List.of("PyTorch", "NLP", "React"),
                List.of("TECHNICAL", "SYSTEM_DESIGN", "MANAGERIAL"),
                "Design automated document intelligence and financial risk scoring pipelines.",
                Instant.now().plus(25, ChronoUnit.DAYS)
        );

        // 5. Applications + Scheduled Interviews + One Offer
        JobApplication appAnanya = createApplication(acmeSde, ananya, ApplicationStatus.INTERVIEWING);
        createApplication(acmeSde, vikram, ApplicationStatus.SHORTLISTED);
        JobApplication appPriya = createApplication(finPulseAi, priya, ApplicationStatus.OFFERED);
        createApplication(acmeIntern, vikram, ApplicationStatus.APPLIED);

        Instant tomorrow10 = Instant.now().plus(1, ChronoUnit.DAYS).truncatedTo(ChronoUnit.HOURS);
        scheduleDemoInterview(appAnanya, 1, InterviewRoundType.TECHNICAL, "Siddharth Rao", "siddharth.rao@acmetech.io",
                tomorrow10, tomorrow10.plus(45, ChronoUnit.MINUTES),
                InterviewMode.VIRTUAL, "https://meet.placegrid.io/acme-tech-101", InterviewStatus.CONFIRMED);

        PlacementOffer offer = new PlacementOffer();
        offer.setApplication(appPriya);
        offer.setOfferedCtcLpa(new BigDecimal("24.00"));
        offer.setRoleTitle("Applied AI & Data Platform Engineer");
        offer.setJoiningDate(LocalDate.now().plusMonths(3));
        offer.setOfferExpiresAt(Instant.now().plus(14, ChronoUnit.DAYS));
        offer.setStatus(OfferStatus.EXTENDED);
        offer.setNotes("Includes relocation allowance and RSU grant.");
        offerRepository.save(offer);
    }

    private User createUser(String fullName, String email, String rawPassword, UserRole role) {
        User u = new User();
        u.setFullName(fullName);
        u.setEmail(email);
        u.setPasswordHash(passwordEncoder.encode(rawPassword));
        u.setRole(role);
        u.setActive(true);
        return userRepository.save(u);
    }

    private RecruiterProfile createRecruiter(User user, String company, String industry, String designation, String website) {
        RecruiterProfile rp = new RecruiterProfile();
        rp.setUser(user);
        rp.setCompanyName(company);
        rp.setIndustry(industry);
        rp.setDesignation(designation);
        rp.setCompanyWebsite(website);
        rp.setVerified(true);
        return recruiterProfileRepository.save(rp);
    }

    private CandidateProfile createCandidateWithResume(
            String name, String email, String password, String phone, String dept, String degree,
            int gradYear, BigDecimal cgpa, BigDecimal expYears, String location, String headline, String resumeText
    ) throws IOException {
        User user = createUser(name, email, password, UserRole.CANDIDATE);
        ParsedResumeResult parsed = structuredResumeParser.parse(resumeText);

        CandidateProfile profile = new CandidateProfile();
        profile.setUser(user);
        profile.setPhone(phone);
        profile.setDepartment(dept);
        profile.setDegree(degree);
        profile.setGraduationYear(gradYear);
        profile.setCgpa(cgpa);
        profile.setYearsOfExperience(expYears);
        profile.setLocation(location);
        profile.setHeadline(headline);
        profile.setLinkedinUrl(parsed.linkedinUrl());
        profile.setGithubUrl(parsed.githubUrl());
        profile.setSkillsJson(jsonCodec.toJson(parsed.skills()));
        profile.setPlacementStatus(PlacementStatus.AVAILABLE);
        profile = candidateProfileRepository.save(profile);

        Path dir = Paths.get(appProperties.storage().resumeDir()).toAbsolutePath().normalize();
        Files.createDirectories(dir);
        String filename = name.toLowerCase().replace(" ", "_") + "_resume.txt";
        Path filePath = dir.resolve("seed_" + filename);
        byte[] bytes = resumeText.getBytes(StandardCharsets.UTF_8);
        Files.write(filePath, bytes);

        Resume resume = new Resume();
        resume.setCandidate(profile);
        resume.setOriginalFilename(filename);
        resume.setStoredFilename("seed_" + filename);
        resume.setContentType("text/plain");
        resume.setFileSizeBytes(bytes.length);
        resume.setStoragePath(filePath.toString());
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
        parsedResumeDataRepository.save(data);

        profile.setActiveResumeId(resume.getId());
        return candidateProfileRepository.save(profile);
    }

    private JobPosting createJob(
            RecruiterProfile recruiter, String title, String company, JobType type, WorkMode mode,
            String location, BigDecimal ctcMin, BigDecimal ctcMax, BigDecimal minCgpa, BigDecimal minExp,
            List<String> depts, List<String> reqSkills, List<String> prefSkills, List<String> rounds,
            String desc, Instant deadline
    ) {
        JobPosting job = new JobPosting();
        job.setRecruiter(recruiter);
        job.setTitle(title);
        job.setCompanyName(company);
        job.setJobType(type);
        job.setWorkMode(mode);
        job.setLocation(location);
        job.setCtcMinLpa(ctcMin);
        job.setCtcMaxLpa(ctcMax);
        job.setMinCgpa(minCgpa);
        job.setMinExperienceYears(minExp);
        job.setEligibleDepartmentsJson(jsonCodec.toJson(depts));
        job.setRequiredSkillsJson(jsonCodec.toJson(reqSkills));
        job.setPreferredSkillsJson(jsonCodec.toJson(prefSkills));
        job.setInterviewRoundsJson(jsonCodec.toJson(rounds));
        job.setDescription(desc);
        job.setApplicationDeadline(deadline);
        job.setStatus(JobStatus.OPEN);
        return jobPostingRepository.save(job);
    }

    private JobApplication createApplication(JobPosting job, CandidateProfile candidate, ApplicationStatus status) {
        Resume resume = candidate.getActiveResumeId() != null
                ? resumeRepository.findById(candidate.getActiveResumeId()).orElse(null)
                : null;
        JobMatchScoringService.MatchEvaluation eval = matchScoringService.evaluate(candidate, null, job);
        JobApplication app = new JobApplication();
        app.setJob(job);
        app.setCandidate(candidate);
        app.setResume(resume);
        app.setStatus(status);
        app.setMatchScore(eval.matchScore());
        app.setMatchedSkillsJson(jsonCodec.toJson(eval.matchedSkills()));
        app.setMissingSkillsJson(jsonCodec.toJson(eval.missingRequiredSkills()));
        app.setEligibilityPassed(eval.eligible());
        app.setEligibilityNotes(eval.eligibilityNotes());
        if (status == ApplicationStatus.INTERVIEWING) {
            candidate.setPlacementStatus(PlacementStatus.INTERVIEWING);
            candidateProfileRepository.save(candidate);
        }
        return jobApplicationRepository.save(app);
    }

    private void scheduleDemoInterview(
            JobApplication app, int round, InterviewRoundType type, String interviewer, String email,
            Instant start, Instant end, InterviewMode mode, String venue, InterviewStatus status
    ) {
        Interview i = new Interview();
        i.setApplication(app);
        i.setRoundNumber(round);
        i.setRoundType(type);
        i.setInterviewerName(interviewer);
        i.setInterviewerEmail(email);
        i.setScheduledStart(start);
        i.setScheduledEnd(end);
        i.setMode(mode);
        i.setMeetingLinkOrVenue(venue);
        i.setStatus(status);
        i.setNotes("Focus on Spring Boot architecture, MySQL indexing, and live coding.");
        interviewRepository.save(i);
    }
}
