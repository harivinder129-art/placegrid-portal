package com.placegrid.portal.service;

import com.placegrid.portal.domain.entity.CandidateProfile;
import com.placegrid.portal.domain.entity.JobPosting;
import com.placegrid.portal.parser.SkillTaxonomy;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class JobMatchScoringService {

    private final SkillTaxonomy skillTaxonomy;
    private final JsonCodec jsonCodec;

    public JobMatchScoringService(SkillTaxonomy skillTaxonomy, JsonCodec jsonCodec) {
        this.skillTaxonomy = skillTaxonomy;
        this.jsonCodec = jsonCodec;
    }

    public MatchEvaluation evaluate(CandidateProfile candidate, List<String> explicitCandidateSkills, JobPosting job) {
        List<String> candidateSkills = skillTaxonomy.normalizeAll(
                explicitCandidateSkills != null && !explicitCandidateSkills.isEmpty()
                        ? explicitCandidateSkills
                        : jsonCodec.toStringList(candidate.getSkillsJson())
        );
        Set<String> candidateSkillSet = candidateSkills.stream()
                .map(s -> s.toLowerCase(Locale.ROOT))
                .collect(Collectors.toSet());

        List<String> requiredSkills = skillTaxonomy.normalizeAll(jsonCodec.toStringList(job.getRequiredSkillsJson()));
        List<String> preferredSkills = skillTaxonomy.normalizeAll(jsonCodec.toStringList(job.getPreferredSkillsJson()));
        List<String> eligibleDepts = jsonCodec.toStringList(job.getEligibleDepartmentsJson());

        List<String> matchedRequired = new ArrayList<>();
        List<String> missingRequired = new ArrayList<>();
        for (String req : requiredSkills) {
            if (candidateSkillSet.contains(req.toLowerCase(Locale.ROOT))) {
                matchedRequired.add(req);
            } else {
                missingRequired.add(req);
            }
        }

        List<String> matchedPreferred = new ArrayList<>();
        for (String pref : preferredSkills) {
            if (candidateSkillSet.contains(pref.toLowerCase(Locale.ROOT))) {
                matchedPreferred.add(pref);
            }
        }

        // Weighted score: Required Skills (50%), Preferred Skills (15%), Experience (15%), Academic CGPA (20%)
        double reqRatio = requiredSkills.isEmpty() ? 1.0 : (double) matchedRequired.size() / requiredSkills.size();
        double prefRatio = preferredSkills.isEmpty() ? 1.0 : (double) matchedPreferred.size() / preferredSkills.size();

        BigDecimal minExp = job.getMinExperienceYears() != null ? job.getMinExperienceYears() : BigDecimal.ZERO;
        BigDecimal candExp = candidate.getYearsOfExperience() != null ? candidate.getYearsOfExperience() : BigDecimal.ZERO;
        double expRatio = minExp.compareTo(BigDecimal.ZERO) <= 0
                ? 1.0
                : Math.min(1.0, candExp.doubleValue() / minExp.doubleValue());

        BigDecimal minCgpa = job.getMinCgpa() != null ? job.getMinCgpa() : BigDecimal.ZERO;
        BigDecimal candCgpa = candidate.getCgpa();
        double cgpaScoreRatio;
        if (minCgpa.compareTo(BigDecimal.ZERO) <= 0) {
            cgpaScoreRatio = 1.0;
        } else if (candCgpa == null) {
            cgpaScoreRatio = 0.3;
        } else if (candCgpa.compareTo(minCgpa) >= 0) {
            cgpaScoreRatio = 1.0;
        } else {
            cgpaScoreRatio = Math.max(0.0, candCgpa.doubleValue() / minCgpa.doubleValue() * 0.7);
        }

        int totalScore = (int) Math.round(
                reqRatio * 50.0 + prefRatio * 15.0 + expRatio * 15.0 + cgpaScoreRatio * 20.0
        );
        totalScore = Math.max(0, Math.min(100, totalScore));

        // Eligibility checks
        List<String> reasons = new ArrayList<>();
        if (minCgpa.compareTo(BigDecimal.ZERO) > 0) {
            if (candCgpa == null) {
                reasons.add("CGPA missing on profile (minimum " + minCgpa + " required)");
            } else if (candCgpa.compareTo(minCgpa) < 0) {
                reasons.add("Minimum CGPA " + minCgpa + " required (profile has " + candCgpa + ")");
            }
        }
        if (!eligibleDepts.isEmpty()) {
            String dept = candidate.getDepartment();
            boolean deptAllowed = dept != null && eligibleDepts.stream()
                    .anyMatch(d -> d.equalsIgnoreCase(dept.trim()) || d.equalsIgnoreCase("ALL"));
            if (!deptAllowed) {
                reasons.add("Eligible departments: " + String.join(", ", eligibleDepts));
            }
        }

        Set<String> allMatched = new LinkedHashSet<>(matchedRequired);
        allMatched.addAll(matchedPreferred);

        boolean eligible = reasons.isEmpty();
        String eligibilityNotes = eligible
                ? "Meets academic and department criteria"
                : String.join("; ", reasons);

        return new MatchEvaluation(
                totalScore,
                eligible,
                List.copyOf(allMatched),
                List.copyOf(missingRequired),
                List.copyOf(matchedPreferred),
                eligibilityNotes
        );
    }

    public record MatchEvaluation(
            int matchScore,
            boolean eligible,
            List<String> matchedSkills,
            List<String> missingRequiredSkills,
            List<String> matchedPreferredSkills,
            String eligibilityNotes
    ) {}
}
