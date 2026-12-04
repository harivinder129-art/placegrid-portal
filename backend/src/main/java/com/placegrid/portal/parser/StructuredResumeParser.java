package com.placegrid.portal.parser;

import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Component
public class StructuredResumeParser {

    private static final Pattern EMAIL_PATTERN =
            Pattern.compile("[A-Za-z0-9._%+\\-]+@[A-Za-z0-9.\\-]+\\.[A-Za-z]{2,}");
    private static final Pattern PHONE_PATTERN =
            Pattern.compile("(?:\\+?\\d{1,3}[\\s\\-.])?(?:\\(?\\d{3,5}\\)?[\\s\\-.]?){1,2}\\d{4,5}");
    private static final Pattern LINKEDIN_PATTERN =
            Pattern.compile("(?:https?://)?(?:www\\.)?linkedin\\.com/in/[A-Za-z0-9_\\-]+/?", Pattern.CASE_INSENSITIVE);
    private static final Pattern GITHUB_PATTERN =
            Pattern.compile("(?:https?://)?(?:www\\.)?github\\.com/[A-Za-z0-9_\\-]+/?", Pattern.CASE_INSENSITIVE);
    private static final Pattern URL_PATTERN =
            Pattern.compile("https?://[A-Za-z0-9\\-._~:/?#\\[\\]@!$&'()*+,;=%]+", Pattern.CASE_INSENSITIVE);

    private static final Pattern CGPA_PATTERN = Pattern.compile(
            "(?:CGPA|GPA|Grade)\\s*[:\\-]?\\s*(\\d{1,2}(?:\\.\\d{1,2})?)(?:\\s*/\\s*(10(?:\\.0+)?|4(?:\\.0+)?))?",
            Pattern.CASE_INSENSITIVE
    );
    private static final Pattern PERCENTAGE_PATTERN = Pattern.compile(
            "(\\d{2}(?:\\.\\d{1,2})?)\\s*%"
    );
    private static final Pattern YEAR_PATTERN = Pattern.compile("\\b(19\\d{2}|20[0-3]\\d)\\b");
    private static final Pattern DEGREE_PATTERN = Pattern.compile(
            "\\b(B\\.?Tech|M\\.?Tech|B\\.?E\\.?|M\\.?E\\.?|B\\.?Sc|M\\.?Sc|BCA|MCA|MBA|BBA|Ph\\.?D|Bachelor(?:\\s+of\\s+[A-Za-z &]+)?|Master(?:\\s+of\\s+[A-Za-z &]+)?)\\b",
            Pattern.CASE_INSENSITIVE
    );

    private static final Pattern DATE_RANGE_PATTERN = Pattern.compile(
            "(?i)\\b((?:jan|feb|mar|apr|may|jun|jul|aug|sep|sept|oct|nov|dec)[a-z]*\\s+\\d{4}|\\d{1,2}/\\d{4}|(?:19|20)\\d{2})\\s*[-–to]+\\s*(present|current|till\\s+date|now|(?:jan|feb|mar|apr|may|jun|jul|aug|sep|sept|oct|nov|dec)[a-z]*\\s+\\d{4}|\\d{1,2}/\\d{4}|(?:19|20)\\d{2})\\b"
    );

    private static final Map<String, Integer> MONTH_MAP = Map.ofEntries(
            Map.entry("jan", 1), Map.entry("feb", 2), Map.entry("mar", 3), Map.entry("apr", 4),
            Map.entry("may", 5), Map.entry("jun", 6), Map.entry("jul", 7), Map.entry("aug", 8),
            Map.entry("sep", 9), Map.entry("sept", 9), Map.entry("oct", 10), Map.entry("nov", 11),
            Map.entry("dec", 12)
    );

    private final SkillTaxonomy skillTaxonomy;

    public StructuredResumeParser(SkillTaxonomy skillTaxonomy) {
        this.skillTaxonomy = skillTaxonomy;
    }

    public ParsedResumeResult parse(String rawText) {
        if (rawText == null || rawText.isBlank()) {
            return new ParsedResumeResult(
                    null, null, null, null, null, null, "", "",
                    List.of(), List.of(), List.of(), List.of(), List.of(),
                    List.of("No extractable text found in resume"),
                    0, null, 0
            );
        }

        List<String> lines = rawText.lines()
                .map(String::trim)
                .filter(l -> !l.isEmpty())
                .toList();

        String email = findFirst(EMAIL_PATTERN, rawText);
        String phone = findPhone(rawText);
        String linkedin = normalizeUrl(findFirst(LINKEDIN_PATTERN, rawText));
        String github = normalizeUrl(findFirst(GITHUB_PATTERN, rawText));
        String portfolio = findPortfolioUrl(rawText, linkedin, github);
        String name = extractName(lines, email);

        Map<String, List<String>> sections = segmentSections(lines);
        String summaryText = String.join(" ", sections.getOrDefault("SUMMARY", List.of()));
        if (summaryText.isBlank() && lines.size() > 3) {
            summaryText = extractImplicitSummary(lines);
        }

        // Combine canonical skill detection across whole text + explicit skills tokens
        Set<String> skills = new LinkedHashSet<>(skillTaxonomy.extractSkills(rawText));
        for (String skillLine : sections.getOrDefault("SKILLS", List.of())) {
            String stripped = skillLine.replaceFirst("^[A-Za-z &/]+:\\s*", "");
            for (String token : stripped.split("[,;|/]")) {
                String canonical = skillTaxonomy.normalizeSkill(token);
                if (!canonical.isEmpty() && canonical.length() <= 35 && !canonical.equalsIgnoreCase(token.trim())) {
                    skills.add(canonical);
                }
            }
        }

        List<ParsedResumeResult.EducationEntry> education = parseEducation(
                sections.getOrDefault("EDUCATION", List.of()), rawText
        );
        BigDecimal detectedCgpa = extractBestCgpa(sections.getOrDefault("EDUCATION", List.of()), rawText);

        List<String> experienceLines = sections.getOrDefault("EXPERIENCE", List.of());
        List<ParsedResumeResult.ExperienceEntry> experiences = parseExperience(experienceLines);
        int totalExperienceMonths = calculateMergedExperienceMonths(
                experienceLines.isEmpty() ? rawText : String.join("\n", experienceLines)
        );
        if (totalExperienceMonths == 0 && !experiences.isEmpty()) {
            totalExperienceMonths = experiences.stream()
                    .mapToInt(ParsedResumeResult.ExperienceEntry::durationMonths)
                    .sum();
        }

        List<ParsedResumeResult.ProjectEntry> projects = parseProjects(sections.getOrDefault("PROJECTS", List.of()));
        List<String> certifications = parseCertifications(sections.getOrDefault("CERTIFICATIONS", List.of()));

        List<String> warnings = new ArrayList<>();
        if (name == null) warnings.add("Candidate full name could not be confidently identified from header");
        if (email == null) warnings.add("Email address not detected in resume");
        if (phone == null) warnings.add("Phone number not detected in resume");
        if (skills.size() < 3) warnings.add("Fewer than 3 recognized technical skills extracted");
        if (education.isEmpty()) warnings.add("Education section or degree credentials not clearly detected");
        if (detectedCgpa == null) warnings.add("CGPA / GPA score not explicitly detected");

        int confidence = computeConfidence(name, email, phone, skills, education, experiences, projects, detectedCgpa);

        return new ParsedResumeResult(
                name,
                email,
                phone,
                linkedin,
                github,
                portfolio,
                summaryText,
                rawText,
                List.copyOf(skills),
                education,
                experiences,
                projects,
                certifications,
                List.copyOf(warnings),
                totalExperienceMonths,
                detectedCgpa,
                confidence
        );
    }

    private Map<String, List<String>> segmentSections(List<String> lines) {
        Map<String, List<String>> sections = new LinkedHashMap<>();
        String current = "HEADER";
        for (String line : lines) {
            String detectedHeading = classifyHeading(line);
            if (detectedHeading != null) {
                current = detectedHeading;
                sections.computeIfAbsent(current, k -> new ArrayList<>());
                continue;
            }
            sections.computeIfAbsent(current, k -> new ArrayList<>()).add(line);
        }
        return sections;
    }

    private String classifyHeading(String line) {
        String clean = line.replaceAll("[:\\-|_•*]+", " ").trim().toLowerCase(Locale.ROOT);
        if (clean.length() > 45 || clean.split("\\s+").length > 5) {
            return null;
        }
        if (clean.matches("^(summary|profile|objective|career objective|about me|professional summary)$")) {
            return "SUMMARY";
        }
        if (clean.matches("^(skills|technical skills|core competencies|tech stack|skills & tools|technologies)$")) {
            return "SKILLS";
        }
        if (clean.matches("^(experience|work experience|professional experience|employment|internships|work history)$")) {
            return "EXPERIENCE";
        }
        if (clean.matches("^(education|academic background|academics|qualifications|educational qualifications)$")) {
            return "EDUCATION";
        }
        if (clean.matches("^(projects|academic projects|key projects|personal projects|selected projects)$")) {
            return "PROJECTS";
        }
        if (clean.matches("^(certifications|certificates|licenses & certifications|achievements|awards & certifications)$")) {
            return "CERTIFICATIONS";
        }
        return null;
    }

    private String extractName(List<String> lines, String email) {
        int limit = Math.min(6, lines.size());
        for (int i = 0; i < limit; i++) {
            String line = lines.get(i);
            String lower = line.toLowerCase(Locale.ROOT);
            if (EMAIL_PATTERN.matcher(line).find()
                    || PHONE_PATTERN.matcher(line).find()
                    || lower.contains("http")
                    || lower.contains("linkedin")
                    || lower.contains("github")
                    || lower.contains("resume")
                    || lower.contains("curriculum vitae")) {
                continue;
            }
            String candidate = line.split("[|•·]")[0].trim();
            String[] words = candidate.split("\\s+");
            if (words.length >= 2 && words.length <= 4 && candidate.matches("^[A-Za-z][A-Za-z.'\\- ]+$")) {
                return candidate;
            }
        }
        if (email != null && email.contains("@")) {
            String local = email.substring(0, email.indexOf('@')).replaceAll("[._\\-0-9]+", " ").trim();
            if (local.split("\\s+").length >= 2) {
                return toTitleCase(local);
            }
        }
        return null;
    }

    private String extractImplicitSummary(List<String> lines) {
        for (String line : lines.subList(1, Math.min(8, lines.size()))) {
            if (line.length() > 60 && !EMAIL_PATTERN.matcher(line).find()) {
                return line;
            }
        }
        return "";
    }

    private List<ParsedResumeResult.EducationEntry> parseEducation(List<String> eduLines, String fullText) {
        List<ParsedResumeResult.EducationEntry> entries = new ArrayList<>();
        List<String> source = eduLines.isEmpty()
                ? fullText.lines().map(String::trim).filter(l -> DEGREE_PATTERN.matcher(l).find()).toList()
                : eduLines;

        for (int i = 0; i < source.size(); i++) {
            String line = source.get(i);
            Matcher degMatcher = DEGREE_PATTERN.matcher(line);
            if (degMatcher.find()) {
                String degree = line;
                String institution = (i + 1 < source.size() && !DEGREE_PATTERN.matcher(source.get(i + 1)).find())
                        ? source.get(i + 1)
                        : "";
                String combined = line + " " + institution;
                String year = findFirst(YEAR_PATTERN, combined);
                String score = findRawScore(combined);
                if (score == null && i + 1 < source.size()) {
                    score = findRawScore(source.get(i + 1));
                }
                entries.add(new ParsedResumeResult.EducationEntry(
                        trimTo(degree, 140),
                        trimTo(institution, 140),
                        year,
                        score
                ));
            }
        }
        if (entries.isEmpty() && !eduLines.isEmpty()) {
            String combined = String.join(" | ", eduLines.subList(0, Math.min(3, eduLines.size())));
            entries.add(new ParsedResumeResult.EducationEntry(
                    trimTo(combined, 140), "", findFirst(YEAR_PATTERN, combined), findRawScore(combined)
            ));
        }
        return entries;
    }

    private BigDecimal extractBestCgpa(List<String> eduLines, String fullText) {
        String searchSpace = eduLines.isEmpty() ? fullText : String.join("\n", eduLines) + "\n" + fullText;
        Matcher m = CGPA_PATTERN.matcher(searchSpace);
        if (m.find()) {
            BigDecimal val = new BigDecimal(m.group(1));
            String scale = m.group(2);
            if (scale != null && scale.startsWith("4") && val.compareTo(new BigDecimal("4.0")) <= 0) {
                return val.multiply(new BigDecimal("2.5")).setScale(2, RoundingMode.HALF_UP);
            }
            if (val.compareTo(BigDecimal.TEN) <= 0) {
                return val.setScale(2, RoundingMode.HALF_UP);
            }
            if (val.compareTo(new BigDecimal("100")) <= 0) {
                return val.divide(BigDecimal.TEN, 2, RoundingMode.HALF_UP);
            }
        }
        Matcher pct = PERCENTAGE_PATTERN.matcher(eduLines.isEmpty() ? "" : String.join("\n", eduLines));
        if (pct.find()) {
            BigDecimal p = new BigDecimal(pct.group(1));
            if (p.compareTo(new BigDecimal("35")) >= 0 && p.compareTo(new BigDecimal("100")) <= 0) {
                return p.divide(BigDecimal.TEN, 2, RoundingMode.HALF_UP);
            }
        }
        return null;
    }

    private String findRawScore(String text) {
        Matcher m = CGPA_PATTERN.matcher(text);
        if (m.find()) {
            return m.group(0).trim();
        }
        Matcher pct = PERCENTAGE_PATTERN.matcher(text);
        if (pct.find()) {
            return pct.group(0).trim();
        }
        return null;
    }

    private List<ParsedResumeResult.ExperienceEntry> parseExperience(List<String> expLines) {
        List<ParsedResumeResult.ExperienceEntry> list = new ArrayList<>();
        String currentHeader = null;
        String currentPeriod = null;
        int currentMonths = 0;
        List<String> highlights = new ArrayList<>();

        for (String line : expLines) {
            Matcher range = DATE_RANGE_PATTERN.matcher(line);
            boolean isBullet = line.startsWith("- ") || line.startsWith("* ");
            if (range.find() && !isBullet) {
                String matchedPeriod = range.group(0);
                int matchedMonths = monthsBetween(range.group(1), range.group(2));
                String remainder = line.replace(matchedPeriod, "").replaceAll("[|()\\[\\],\\-]+$", "").trim();

                if (currentHeader != null && (currentPeriod == null || currentPeriod.isEmpty()) && remainder.isEmpty()) {
                    currentPeriod = matchedPeriod;
                    currentMonths = matchedMonths;
                } else {
                    if (currentHeader != null) {
                        list.add(buildExperienceEntry(currentHeader, currentPeriod, currentMonths, highlights));
                    }
                    currentPeriod = matchedPeriod;
                    currentMonths = matchedMonths;
                    currentHeader = remainder.isEmpty() ? line : remainder;
                    highlights = new ArrayList<>();
                }
            } else if (currentHeader == null && !isBullet) {
                currentHeader = line;
                currentPeriod = "";
                currentMonths = 0;
            } else {
                String cleanHighlight = line.replaceFirst("^[-*•]\\s*", "").trim();
                if (!cleanHighlight.isEmpty() && highlights.size() < 5) {
                    highlights.add(cleanHighlight);
                }
            }
        }
        if (currentHeader != null) {
            list.add(buildExperienceEntry(currentHeader, currentPeriod, currentMonths, highlights));
        }
        return list;
    }

    private ParsedResumeResult.ExperienceEntry buildExperienceEntry(
            String header, String period, int months, List<String> highlights
    ) {
        String role = header;
        String company = "";
        String[] split = header.split("\\s+(?:at|@)\\s+|\\s*[|,–-]\\s*", 2);
        if (split.length == 2) {
            role = split[0].trim();
            company = split[1].trim();
        }
        return new ParsedResumeResult.ExperienceEntry(
                trimTo(role, 120),
                trimTo(company, 120),
                period == null ? "" : period,
                months,
                List.copyOf(highlights)
        );
    }

    private int calculateMergedExperienceMonths(String text) {
        Matcher m = DATE_RANGE_PATTERN.matcher(text);
        List<int[]> intervals = new ArrayList<>();
        while (m.find()) {
            YearMonth start = parseYearMonth(m.group(1));
            YearMonth end = parseYearMonth(m.group(2));
            if (start != null && end != null && !end.isBefore(start)) {
                int s = start.getYear() * 12 + start.getMonthValue();
                int e = end.getYear() * 12 + end.getMonthValue() + 1;
                if (e - s <= 240) {
                    intervals.add(new int[]{s, e});
                }
            }
        }
        if (intervals.isEmpty()) {
            return 0;
        }
        intervals.sort(Comparator.comparingInt(a -> a[0]));
        int total = 0;
        int curStart = intervals.get(0)[0];
        int curEnd = intervals.get(0)[1];
        for (int i = 1; i < intervals.size(); i++) {
            int[] next = intervals.get(i);
            if (next[0] <= curEnd) {
                curEnd = Math.max(curEnd, next[1]);
            } else {
                total += (curEnd - curStart);
                curStart = next[0];
                curEnd = next[1];
            }
        }
        total += (curEnd - curStart);
        return total;
    }

    private int monthsBetween(String rawStart, String rawEnd) {
        YearMonth start = parseYearMonth(rawStart);
        YearMonth end = parseYearMonth(rawEnd);
        if (start == null || end == null || end.isBefore(start)) {
            return 0;
        }
        return (end.getYear() - start.getYear()) * 12 + (end.getMonthValue() - start.getMonthValue()) + 1;
    }

    private YearMonth parseYearMonth(String raw) {
        if (raw == null) {
            return null;
        }
        String lower = raw.trim().toLowerCase(Locale.ROOT);
        if (lower.contains("present") || lower.contains("current") || lower.contains("now") || lower.contains("till")) {
            return YearMonth.now();
        }
        if (lower.matches("\\d{4}")) {
            return YearMonth.of(Integer.parseInt(lower), 6);
        }
        if (lower.matches("\\d{1,2}/\\d{4}")) {
            String[] parts = lower.split("/");
            int month = Math.max(1, Math.min(12, Integer.parseInt(parts[0])));
            int year = Integer.parseInt(parts[1]);
            return YearMonth.of(year, month);
        }
        String[] tokens = lower.split("\\s+");
        if (tokens.length >= 2) {
            String monthKey = tokens[0].substring(0, Math.min(4, tokens[0].length()));
            Integer m = MONTH_MAP.get(monthKey);
            if (m == null && tokens[0].length() >= 3) {
                m = MONTH_MAP.get(tokens[0].substring(0, 3));
            }
            if (m != null && tokens[1].matches("\\d{4}")) {
                return YearMonth.of(Integer.parseInt(tokens[1]), m);
            }
        }
        return null;
    }

    private List<ParsedResumeResult.ProjectEntry> parseProjects(List<String> projectLines) {
        List<ParsedResumeResult.ProjectEntry> projects = new ArrayList<>();
        String title = null;
        StringBuilder summary = new StringBuilder();
        for (String line : projectLines) {
            boolean isBullet = line.startsWith("- ") || line.startsWith("* ");
            if (!isBullet && line.length() < 95) {
                if (title != null) {
                    String desc = summary.toString().trim();
                    projects.add(new ParsedResumeResult.ProjectEntry(
                            title, desc, skillTaxonomy.extractSkills(title + " " + desc)
                    ));
                }
                title = line.replaceFirst("[:\\-]+$", "").trim();
                summary = new StringBuilder();
            } else {
                String clean = line.replaceFirst("^[-*•]\\s*", "").trim();
                if (!summary.isEmpty()) summary.append(' ');
                summary.append(clean);
            }
        }
        if (title != null) {
            String desc = summary.toString().trim();
            projects.add(new ParsedResumeResult.ProjectEntry(
                    title, desc, skillTaxonomy.extractSkills(title + " " + desc)
            ));
        }
        return projects;
    }

    private List<String> parseCertifications(List<String> certLines) {
        return certLines.stream()
                .map(l -> l.replaceFirst("^[-*•]\\s*", "").trim())
                .filter(l -> !l.isEmpty())
                .limit(12)
                .toList();
    }

    private int computeConfidence(
            String name,
            String email,
            String phone,
            Set<String> skills,
            List<ParsedResumeResult.EducationEntry> education,
            List<ParsedResumeResult.ExperienceEntry> experiences,
            List<ParsedResumeResult.ProjectEntry> projects,
            BigDecimal cgpa
    ) {
        int score = 0;
        if (name != null) score += 15;
        if (email != null) score += 15;
        if (phone != null) score += 10;
        if (skills.size() >= 5) score += 25;
        else if (!skills.isEmpty()) score += 12;
        if (!education.isEmpty()) score += 15;
        if (cgpa != null) score += 5;
        if (!experiences.isEmpty() || !projects.isEmpty()) score += 15;
        return Math.min(100, score);
    }

    private String findPhone(String text) {
        Matcher m = PHONE_PATTERN.matcher(text);
        while (m.find()) {
            String digits = m.group().replaceAll("\\D", "");
            if (digits.length() >= 10 && digits.length() <= 13) {
                return m.group().trim();
            }
        }
        return null;
    }

    private String findPortfolioUrl(String text, String linkedin, String github) {
        Matcher m = URL_PATTERN.matcher(text);
        while (m.find()) {
            String url = m.group();
            String lower = url.toLowerCase(Locale.ROOT);
            if (!lower.contains("linkedin.com") && !lower.contains("github.com")) {
                return url;
            }
        }
        return null;
    }

    private String findFirst(Pattern pattern, String text) {
        Matcher m = pattern.matcher(text);
        return m.find() ? m.group().trim() : null;
    }

    private String normalizeUrl(String url) {
        if (url == null) return null;
        return url.startsWith("http") ? url : "https://" + url;
    }

    private String toTitleCase(String input) {
        String[] parts = input.split("\\s+");
        StringBuilder sb = new StringBuilder();
        for (String p : parts) {
            if (p.isEmpty()) continue;
            if (!sb.isEmpty()) sb.append(' ');
            sb.append(Character.toUpperCase(p.charAt(0))).append(p.substring(1).toLowerCase(Locale.ROOT));
        }
        return sb.toString();
    }

    private String trimTo(String text, int max) {
        if (text == null) return "";
        return text.length() <= max ? text : text.substring(0, max - 3) + "...";
    }
}
