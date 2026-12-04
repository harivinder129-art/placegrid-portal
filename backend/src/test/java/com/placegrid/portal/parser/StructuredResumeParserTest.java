package com.placegrid.portal.parser;

import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.PDPage;
import org.apache.pdfbox.pdmodel.PDPageContentStream;
import org.apache.pdfbox.pdmodel.font.PDType1Font;
import org.apache.pdfbox.pdmodel.font.Standard14Fonts;
import org.apache.poi.xwpf.usermodel.XWPFDocument;
import org.apache.poi.xwpf.usermodel.XWPFParagraph;
import org.apache.poi.xwpf.usermodel.XWPFTable;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayOutputStream;
import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;

class StructuredResumeParserTest {

    private final SkillTaxonomy skillTaxonomy = new SkillTaxonomy();
    private final DocumentTextExtractor extractor = new DocumentTextExtractor();
    private final StructuredResumeParser parser = new StructuredResumeParser(skillTaxonomy);

    @Test
    void shouldNormalizeSkillsAndAvoidFalsePositives() {
        String text = """
                Riya Verma
                riya.verma@campus.edu | +91 98765 12345
                linkedin.com/in/riya-verma | github.com/riyaverma

                SKILLS
                Languages: Java 21, TypeScript, C++, SQL
                Frameworks & Cloud: SpringBoot, ReactJS, MySQL, k8s, Docker, .NET

                EDUCATION
                B.Tech Computer Science
                NIT Trichy | 2026 | CGPA: 8.94/10

                EXPERIENCE
                Backend Intern at TechCorp
                Jan 2025 - Jun 2025
                - Built Spring Boot REST APIs backed by MySQL.
                Parallel Research Intern at LabX
                Mar 2025 - Jun 2025
                - Containerized microservices using Docker and Kubernetes.
                """;

        ParsedResumeResult result = parser.parse(text);

        assertEquals("Riya Verma", result.extractedName());
        assertEquals("riya.verma@campus.edu", result.extractedEmail());
        assertNotNull(result.extractedPhone());
        assertEquals("https://linkedin.com/in/riya-verma", result.linkedinUrl());
        assertEquals("https://github.com/riyaverma", result.githubUrl());

        assertTrue(result.skills().contains("Java"));
        assertTrue(result.skills().contains("Spring Boot"));
        assertTrue(result.skills().contains("React"));
        assertTrue(result.skills().contains("MySQL"));
        assertTrue(result.skills().contains("Kubernetes"));
        assertTrue(result.skills().contains("C++"));
        assertTrue(result.skills().contains(".NET"));
        assertFalse(result.skills().contains("JavaScript"), "Java alone should not falsely match JavaScript");
        assertFalse(result.skills().contains("C"), "React/TechCorp should not falsely match C");

        assertEquals(new BigDecimal("8.94"), result.detectedCgpa());
        // Merged Jan-Jun + Mar-Jun = 6 months (not 10)
        assertEquals(6, result.estimatedExperienceMonths());
        assertTrue(result.parseConfidence() >= 85);
    }

    @Test
    void shouldExtractAndParseRealPdfResume() throws Exception {
        byte[] pdfBytes;
        try (PDDocument doc = new PDDocument()) {
            PDPage page = new PDPage();
            doc.addPage(page);
            try (PDPageContentStream cs = new PDPageContentStream(doc, page)) {
                cs.beginText();
                cs.setFont(new PDType1Font(Standard14Fonts.FontName.HELVETICA), 11);
                cs.setLeading(14.5f);
                cs.newLineAtOffset(50, 740);
                String[] lines = {
                        "Arjun Kulkarni",
                        "arjun.k@campus.edu | +91 91234 56789",
                        "SKILLS",
                        "Java, Spring Boot, React, MySQL, AWS, Docker",
                        "EDUCATION",
                        "B.Tech Computer Science, COEP 2026 | CGPA: 8.60/10",
                        "PROJECTS",
                        "Placement Portal",
                        "- Built automated resume parser and interview scheduler."
                };
                for (String line : lines) {
                    cs.showText(line);
                    cs.newLine();
                }
                cs.endText();
            }
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            doc.save(out);
            pdfBytes = out.toByteArray();
        }

        String text = extractor.extractText("arjun_resume.pdf", "application/pdf", pdfBytes);
        ParsedResumeResult result = parser.parse(text);

        assertEquals("Arjun Kulkarni", result.extractedName());
        assertEquals("arjun.k@campus.edu", result.extractedEmail());
        assertTrue(result.skills().containsAll(java.util.List.of("Java", "Spring Boot", "React", "MySQL", "AWS", "Docker")));
        assertEquals(new BigDecimal("8.60"), result.detectedCgpa());
    }

    @Test
    void shouldExtractAndParseRealDocxResumeIncludingTables() throws Exception {
        byte[] docxBytes;
        try (XWPFDocument doc = new XWPFDocument()) {
            XWPFParagraph p1 = doc.createParagraph();
            p1.createRun().setText("Meera Iyer");
            XWPFParagraph p2 = doc.createParagraph();
            p2.createRun().setText("meera.iyer@campus.edu | +91 99887 76655");

            XWPFTable table = doc.createTable(2, 2);
            table.getRow(0).getCell(0).setText("SKILLS");
            table.getRow(0).getCell(1).setText("Python, FastAPI, PostgreSQL, React, TypeScript");
            table.getRow(1).getCell(0).setText("EDUCATION");
            table.getRow(1).getCell(1).setText("M.Tech AI 2026 | GPA: 3.80/4.0");

            ByteArrayOutputStream out = new ByteArrayOutputStream();
            doc.write(out);
            docxBytes = out.toByteArray();
        }

        String text = extractor.extractText(
                "meera_resume.docx",
                "application/vnd.openxmlformats-officedocument.wordprocessingml.document",
                docxBytes
        );
        ParsedResumeResult result = parser.parse(text);

        assertEquals("Meera Iyer", result.extractedName());
        assertEquals("meera.iyer@campus.edu", result.extractedEmail());
        assertTrue(result.skills().containsAll(java.util.List.of("Python", "FastAPI", "PostgreSQL", "React", "TypeScript")));
        assertEquals(new BigDecimal("9.50"), result.detectedCgpa());
    }
}
