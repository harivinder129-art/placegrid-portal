package com.placegrid.portal;

import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.io.ByteArrayOutputStream;
import java.time.Instant;
import java.time.temporal.ChronoUnit;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class PlacementPortalIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void fullPlacementLifecycleFromResumeUploadToAcceptedOffer() throws Exception {
        // 1. Register Recruiter
        String recruiterRegBody = """
                {
                  "fullName": "Neha Kapoor",
                  "email": "neha.kapoor@cloudnova.io",
                  "password": "Password123!",
                  "role": "RECRUITER",
                  "companyName": "CloudNova Systems",
                  "industry": "Enterprise Cloud",
                  "designation": "Engineering Recruiter"
                }
                """;
        MvcResult recResult = mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(recruiterRegBody))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andReturn();
        String recruiterToken = extractJson(recResult).get("token").asString();

        // 2. Recruiter posts an open job drive
        String createJobBody = """
                {
                  "title": "Platform Java Engineer",
                  "jobType": "FULL_TIME",
                  "workMode": "HYBRID",
                  "location": "Bengaluru",
                  "ctcMinLpa": 18.0,
                  "ctcMaxLpa": 24.0,
                  "minCgpa": 7.50,
                  "minExperienceYears": 0.5,
                  "eligibleDepartments": ["Computer Science", "Information Technology"],
                  "requiredSkills": ["Java", "Spring Boot", "React", "MySQL"],
                  "preferredSkills": ["Docker", "TypeScript"],
                  "interviewRounds": ["TECHNICAL", "HR"],
                  "description": "Build enterprise backend microservices and React portals."
                }
                """;
        MvcResult jobResult = mockMvc.perform(post("/api/jobs")
                        .header("Authorization", "Bearer " + recruiterToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createJobBody))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.companyName").value("CloudNova Systems"))
                .andReturn();
        long jobId = extractJson(jobResult).get("id").asLong();

        // 3. Register Candidate 1 (eligible) & Candidate 2 (low CGPA)
        String cand1Token = registerCandidate("Karan Malhotra", "karan.m@campus.edu", "Computer Science");
        String cand2Token = registerCandidate("Dev Joshi", "dev.j@campus.edu", "Computer Science");

        mockMvc.perform(put("/api/candidates/me/profile")
                        .header("Authorization", "Bearer " + cand1Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "department": "Computer Science",
                                  "degree": "B.Tech CS",
                                  "graduationYear": 2026
                                }
                                """))
                .andExpect(status().isOk());

        mockMvc.perform(put("/api/candidates/me/profile")
                        .header("Authorization", "Bearer " + cand2Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "department": "Computer Science",
                                  "cgpa": 6.80,
                                  "skills": ["Java", "MySQL"]
                                }
                                """))
                .andExpect(status().isOk());

        // 4. Candidate 1 uploads a real PDF resume -> triggers automated parsing
        byte[] pdfBytes = createSampleResumePdf(
                "Karan Malhotra",
                "karan.m@campus.edu | +91 98111 22334 | github.com/karanm",
                "SKILLS",
                "Java, Spring Boot, React, TypeScript, MySQL, Docker, Git",
                "EDUCATION",
                "B.Tech Computer Science 2026 | CGPA: 8.85/10",
                "EXPERIENCE",
                "Backend Intern at ScaleOps",
                "Jan 2025 - Sep 2025",
                "- Built Spring Boot + MySQL services and React dashboards."
        );
        MockMultipartFile resumePart = new MockMultipartFile(
                "file",
                "karan_resume.pdf",
                "application/pdf",
                pdfBytes
        );

        MvcResult uploadRes = mockMvc.perform(multipart("/api/resumes/upload")
                        .file(resumePart)
                        .header("Authorization", "Bearer " + cand1Token))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.parseStatus").value("PARSED"))
                .andExpect(jsonPath("$.parseConfidence", greaterThanOrEqualTo(75)))
                .andExpect(jsonPath("$.parsedData.skills", hasItems("Java", "Spring Boot", "React", "MySQL", "Docker")))
                .andExpect(jsonPath("$.parsedData.detectedCgpa").value(8.85))
                .andReturn();
        long resumeId = extractJson(uploadRes).get("id").asLong();

        // 5. Candidate 1 checks match preview & applies
        mockMvc.perform(get("/api/jobs/" + jobId + "/match-preview")
                        .header("Authorization", "Bearer " + cand1Token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.eligible").value(true))
                .andExpect(jsonPath("$.matchScore", greaterThanOrEqualTo(90)));

        MvcResult applyRes = mockMvc.perform(post("/api/applications")
                        .header("Authorization", "Bearer " + cand1Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"jobId\":" + jobId + ",\"resumeId\":" + resumeId + "}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("APPLIED"))
                .andExpect(jsonPath("$.matchScore", greaterThanOrEqualTo(90)))
                .andReturn();
        long applicationId = extractJson(applyRes).get("id").asLong();

        // Candidate 2 fails CGPA eligibility check
        mockMvc.perform(post("/api/applications")
                        .header("Authorization", "Bearer " + cand2Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"jobId\":" + jobId + "}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", containsString("CGPA")));

        // 6. Recruiter shortlists Candidate 1 and schedules Interview Round 1
        mockMvc.perform(patch("/api/applications/" + applicationId + "/status")
                        .header("Authorization", "Bearer " + recruiterToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"SHORTLISTED\",\"recruiterNotes\":\"Strong full-stack match\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("SHORTLISTED"));

        Instant slotStart = Instant.now().plus(2, ChronoUnit.DAYS).truncatedTo(ChronoUnit.HOURS);
        Instant slotEnd = slotStart.plus(45, ChronoUnit.MINUTES);

        String scheduleBody = """
                {
                  "applicationId": %d,
                  "roundNumber": 1,
                  "roundType": "TECHNICAL",
                  "interviewerName": "Vikash Iyer",
                  "interviewerEmail": "vikash@cloudnova.io",
                  "scheduledStart": "%s",
                  "scheduledEnd": "%s",
                  "mode": "VIRTUAL",
                  "meetingLinkOrVenue": "https://meet.cloudnova.io/room-1",
                  "notes": "Assess Java & MySQL design"
                }
                """.formatted(applicationId, slotStart, slotEnd);

        MvcResult interviewRes = mockMvc.perform(post("/api/interviews")
                        .header("Authorization", "Bearer " + recruiterToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(scheduleBody))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("SCHEDULED"))
                .andReturn();
        long interviewId = extractJson(interviewRes).get("id").asLong();

        // Overlapping interview attempt returns 409 Conflict with conflict details and suggested slots
        String overlapBody = """
                {
                  "applicationId": %d,
                  "roundNumber": 2,
                  "roundType": "HR",
                  "interviewerName": "Meera Sen",
                  "interviewerEmail": "meera@cloudnova.io",
                  "scheduledStart": "%s",
                  "scheduledEnd": "%s",
                  "mode": "VIRTUAL",
                  "meetingLinkOrVenue": "https://meet.cloudnova.io/room-2"
                }
                """.formatted(applicationId, slotStart.plus(15, ChronoUnit.MINUTES), slotEnd.plus(15, ChronoUnit.MINUTES));

        mockMvc.perform(post("/api/interviews")
                        .header("Authorization", "Bearer " + recruiterToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(overlapBody))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.details.conflicts", hasSize(greaterThanOrEqualTo(1))))
                .andExpect(jsonPath("$.details.suggestedSlots", hasSize(3)));

        // Candidate confirms interview
        mockMvc.perform(patch("/api/interviews/" + interviewId + "/confirm")
                        .header("Authorization", "Bearer " + cand1Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"note\":\"Confirmed, looking forward to it!\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CONFIRMED"));

        // Recruiter submits interview feedback scorecard
        mockMvc.perform(post("/api/interviews/" + interviewId + "/feedback")
                        .header("Authorization", "Bearer " + recruiterToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "technicalRating": 5,
                                  "communicationRating": 5,
                                  "problemSolvingRating": 4,
                                  "overallRecommendation": "STRONG_HIRE",
                                  "comments": "Excellent command over Spring Boot, MySQL indexing, and React.",
                                  "advanceToOffer": true,
                                  "rejectApplication": false
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("COMPLETED"))
                .andExpect(jsonPath("$.feedback.overallRecommendation").value("STRONG_HIRE"));

        // 7. Recruiter extends Placement Offer and Candidate accepts
        MvcResult offerRes = mockMvc.perform(post("/api/offers")
                        .header("Authorization", "Bearer " + recruiterToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "applicationId": %d,
                                  "offeredCtcLpa": 22.50,
                                  "roleTitle": "Platform Java Engineer",
                                  "joiningDate": "2026-07-01",
                                  "notes": "Welcome to CloudNova!"
                                }
                                """.formatted(applicationId)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("EXTENDED"))
                .andReturn();
        long offerId = extractJson(offerRes).get("id").asLong();

        mockMvc.perform(patch("/api/offers/" + offerId + "/respond")
                        .header("Authorization", "Bearer " + cand1Token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"decision\":\"ACCEPT\",\"notes\":\"Delighted to accept!\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ACCEPTED"));

        // 8. Verify Analytics Overview reflects placed candidate and offer
        mockMvc.perform(get("/api/analytics/overview")
                        .header("Authorization", "Bearer " + recruiterToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.placedCandidates").value(1))
                .andExpect(jsonPath("$.totalResumesParsed").value(1))
                .andExpect(jsonPath("$.offersAccepted").value(1));
    }

    private String registerCandidate(String fullName, String email, String dept) throws Exception {
        String body = """
                {
                  "fullName": "%s",
                  "email": "%s",
                  "password": "Password123!",
                  "role": "CANDIDATE",
                  "department": "%s",
                  "degree": "B.Tech",
                  "graduationYear": 2026
                }
                """.formatted(fullName, email, dept);
        MvcResult res = mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andReturn();
        return extractJson(res).get("token").asString();
    }

    private JsonNode extractJson(MvcResult res) throws Exception {
        return objectMapper.readTree(res.getResponse().getContentAsString());
    }

    private byte[] createSampleResumePdf(String... lines) throws Exception {
        try (PDDocument doc = new PDDocument()) {
            PDPage page = new PDPage();
            doc.addPage(page);
            try (PDPageContentStream cs = new PDPageContentStream(doc, page)) {
                cs.beginText();
                cs.setFont(new PDType1Font(Standard14Fonts.FontName.HELVETICA), 11);
                cs.setLeading(14.5f);
                cs.newLineAtOffset(50, 740);
                for (String line : lines) {
                    cs.showText(line);
                    cs.newLine();
                }
                cs.endText();
            }
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            doc.save(out);
            return out.toByteArray();
        }
    }
}
