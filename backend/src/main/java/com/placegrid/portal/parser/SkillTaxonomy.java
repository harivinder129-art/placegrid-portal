package com.placegrid.portal.parser;

import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

@Component
public class SkillTaxonomy {

    private record SkillRule(String canonical, List<Pattern> patterns) {}

    private final List<SkillRule> rules;
    private final Map<String, String> aliasLookup;

    public SkillTaxonomy() {
        Map<String, List<String>> definitions = new LinkedHashMap<>();
        // Languages
        definitions.put("Java", List.of("java", "core java", "java 17", "java 21", "java 25", "java 26", "jdk"));
        definitions.put("Python", List.of("python", "python3"));
        definitions.put("JavaScript", List.of("javascript", "es6", "ecmascript", "js"));
        definitions.put("TypeScript", List.of("typescript", "ts"));
        definitions.put("C++", List.of("c++", "cpp"));
        definitions.put("C#", List.of("c#", "csharp", "c-sharp"));
        definitions.put("C", List.of("c programming", "ansi c"));
        definitions.put("Go", List.of("golang", "go lang"));
        definitions.put("Rust", List.of("rust"));
        definitions.put("Kotlin", List.of("kotlin"));
        definitions.put("Scala", List.of("scala"));
        definitions.put("SQL", List.of("sql", "t-sql", "pl/sql"));
        definitions.put("HTML/CSS", List.of("html", "html5", "css", "css3"));

        // Backend & Frameworks
        definitions.put("Spring Boot", List.of("spring boot", "springboot", "spring-boot"));
        definitions.put("Spring Framework", List.of("spring framework", "spring mvc", "spring data", "spring cloud"));
        definitions.put("Spring Security", List.of("spring security"));
        definitions.put("Hibernate/JPA", List.of("hibernate", "jpa", "spring data jpa"));
        definitions.put("Node.js", List.of("node.js", "nodejs", "node js"));
        definitions.put("Express.js", List.of("express.js", "expressjs", "express"));
        definitions.put("Django", List.of("django"));
        definitions.put("FastAPI", List.of("fastapi"));
        definitions.put("Flask", List.of("flask"));
        definitions.put(".NET", List.of(".net", "asp.net", "dotnet"));
        definitions.put("GraphQL", List.of("graphql"));
        definitions.put("REST APIs", List.of("rest api", "rest apis", "restful", "rest"));
        definitions.put("gRPC", List.of("grpc"));
        definitions.put("Microservices", List.of("microservices", "microservice"));

        // Frontend
        definitions.put("React", List.of("react", "react.js", "reactjs"));
        definitions.put("Next.js", List.of("next.js", "nextjs"));
        definitions.put("Angular", List.of("angular", "angularjs"));
        definitions.put("Vue.js", List.of("vue", "vue.js", "vuejs"));
        definitions.put("Redux", List.of("redux", "redux toolkit"));
        definitions.put("Tailwind CSS", List.of("tailwind", "tailwind css", "tailwindcss"));
        definitions.put("Vite", List.of("vite"));

        // Databases & Messaging
        definitions.put("MySQL", List.of("mysql"));
        definitions.put("PostgreSQL", List.of("postgresql", "postgres"));
        definitions.put("MongoDB", List.of("mongodb", "mongo"));
        definitions.put("Redis", List.of("redis"));
        definitions.put("Oracle DB", List.of("oracle db", "oracle database"));
        definitions.put("Elasticsearch", List.of("elasticsearch", "elastic search"));
        definitions.put("Apache Kafka", List.of("kafka", "apache kafka"));
        definitions.put("RabbitMQ", List.of("rabbitmq"));

        // Cloud, DevOps & Build
        definitions.put("AWS", List.of("aws", "amazon web services", "ec2", "s3", "lambda", "rds"));
        definitions.put("Google Cloud", List.of("gcp", "google cloud", "bigquery", "cloud run"));
        definitions.put("Azure", List.of("azure", "microsoft azure"));
        definitions.put("Docker", List.of("docker", "dockerfile", "docker compose"));
        definitions.put("Kubernetes", List.of("kubernetes", "k8s"));
        definitions.put("Terraform", List.of("terraform"));
        definitions.put("CI/CD", List.of("ci/cd", "cicd", "github actions", "jenkins", "gitlab ci"));
        definitions.put("Git", List.of("git", "github", "gitlab"));
        definitions.put("Linux", List.of("linux", "ubuntu", "bash", "shell scripting"));
        definitions.put("Maven", List.of("maven"));
        definitions.put("Gradle", List.of("gradle"));

        // Architecture, Testing & Data/AI
        definitions.put("System Design", List.of("system design", "distributed systems", "high availability"));
        definitions.put("Data Structures & Algorithms", List.of("data structures", "algorithms", "dsa", "leetcode"));
        definitions.put("Object-Oriented Design", List.of("oop", "object oriented", "object-oriented", "design patterns"));
        definitions.put("JUnit", List.of("junit", "junit 5", "junit5"));
        definitions.put("Mockito", List.of("mockito"));
        definitions.put("Playwright", List.of("playwright"));
        definitions.put("Selenium", List.of("selenium"));
        definitions.put("Apache Spark", List.of("apache spark", "pyspark", "spark"));
        definitions.put("Machine Learning", List.of("machine learning", "ml"));
        definitions.put("Deep Learning", List.of("deep learning", "neural networks"));
        definitions.put("NLP", List.of("nlp", "natural language processing"));
        definitions.put("PyTorch", List.of("pytorch"));
        definitions.put("TensorFlow", List.of("tensorflow"));
        definitions.put("Pandas", List.of("pandas"));
        definitions.put("NumPy", List.of("numpy"));
        definitions.put("Scikit-Learn", List.of("scikit-learn", "sklearn"));
        definitions.put("Power BI", List.of("power bi", "powerbi"));
        definitions.put("Tableau", List.of("tableau"));
        definitions.put("Agile/Scrum", List.of("agile", "scrum", "jira"));

        List<SkillRule> built = new ArrayList<>();
        Map<String, String> lookup = new LinkedHashMap<>();

        for (Map.Entry<String, List<String>> entry : definitions.entrySet()) {
            String canonical = entry.getKey();
            lookup.put(canonical.toLowerCase(Locale.ROOT), canonical);
            List<Pattern> patterns = new ArrayList<>();
            for (String alias : entry.getValue()) {
                lookup.put(alias.toLowerCase(Locale.ROOT), canonical);
                patterns.add(compileBoundaryPattern(alias));
            }
            built.add(new SkillRule(canonical, patterns));
        }

        this.rules = List.copyOf(built);
        this.aliasLookup = Map.copyOf(lookup);
    }

    public List<String> extractSkills(String text) {
        if (text == null || text.isBlank()) {
            return List.of();
        }
        Set<String> matched = new LinkedHashSet<>();
        for (SkillRule rule : rules) {
            for (Pattern p : rule.patterns()) {
                if (p.matcher(text).find()) {
                    matched.add(rule.canonical());
                    break;
                }
            }
        }
        return List.copyOf(matched);
    }

    public String normalizeSkill(String rawSkill) {
        if (rawSkill == null) {
            return "";
        }
        String trimmed = rawSkill.trim();
        if (trimmed.isEmpty()) {
            return "";
        }
        return aliasLookup.getOrDefault(trimmed.toLowerCase(Locale.ROOT), trimmed);
    }

    public List<String> normalizeAll(List<String> rawSkills) {
        if (rawSkills == null || rawSkills.isEmpty()) {
            return List.of();
        }
        Set<String> normalized = new LinkedHashSet<>();
        for (String skill : rawSkills) {
            String clean = normalizeSkill(skill);
            if (!clean.isEmpty()) {
                normalized.add(clean);
            }
        }
        return List.copyOf(normalized);
    }

    private Pattern compileBoundaryPattern(String alias) {
        String quoted = Pattern.quote(alias);
        // Word boundaries fail cleanly on symbols like C++, C#, .NET; use non-alphanumeric boundary lookarounds
        return Pattern.compile("(?<![A-Za-z0-9_])" + quoted + "(?![A-Za-z0-9_])", Pattern.CASE_INSENSITIVE);
    }
}
