package com.fixora.fixora.service.impl;

import com.fixora.fixora.config.AppProperties;
import com.fixora.fixora.dto.request.AiAnalyzeRequest;
import com.fixora.fixora.dto.response.AiAnalysisResponse;
import com.fixora.fixora.entity.IssueCategory;
import com.fixora.fixora.enums.AiAnalysisSource;
import com.fixora.fixora.enums.ComplaintPriority;
import com.fixora.fixora.repository.IssueCategoryRepository;
import com.fixora.fixora.service.AiCategorizationService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

@Service
public class AiCategorizationServiceImpl implements AiCategorizationService {

    private static final Logger log = LoggerFactory.getLogger(AiCategorizationServiceImpl.class);

    private static final List<String> URGENT_KEYWORDS = List.of(
            "live wire", "electrocution", "sparking", "exposed electrical", "fire", "collapse",
            "sinkhole", "burst main", "sewage overflow", "flooding", "hospital", "school gate",
            "severe", "emergency", "gas leak", "open manhole"
    );
    private static final List<String> HIGH_KEYWORDS = List.of(
            "outage", "blackout", "broken pole", "major leak", "contaminated", "blocked road",
            "overflowing", "deep pothole", "waterlogging", "no water", "hanging cable", "accident"
    );
    private static final List<String> LOW_KEYWORDS = List.of(
            "faded", "minor", "cosmetic", "repaint", "trim", "small crack", "request"
    );

    private final AppProperties appProperties;
    private final IssueCategoryRepository categoryRepository;
    private final ObjectMapper objectMapper;
    private final HttpClient httpClient;

    public AiCategorizationServiceImpl(
            AppProperties appProperties,
            IssueCategoryRepository categoryRepository,
            ObjectMapper objectMapper
    ) {
        this.appProperties = appProperties;
        this.categoryRepository = categoryRepository;
        this.objectMapper = objectMapper;
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofMillis(Math.max(2000, appProperties.getAi().getTimeoutMs())))
                .build();
    }

    @Override
    @Transactional(readOnly = true)
    public AiAnalysisResponse analyze(AiAnalyzeRequest request) {
        return analyze(request.title(), request.description());
    }

    @Override
    @Transactional(readOnly = true)
    public AiAnalysisResponse analyze(String title, String description) {
        List<IssueCategory> activeCategories = categoryRepository.findByActiveTrueOrderByCategoryNameAsc();
        if (activeCategories.isEmpty()) {
            return new AiAnalysisResponse(
                    null,
                    null,
                    ComplaintPriority.MEDIUM,
                    null,
                    "No active issue categories are configured; defaulted priority to MEDIUM.",
                    AiAnalysisSource.RULE_BASED
            );
        }

        String apiKey = appProperties.getAi().getGeminiApiKey();
        if (apiKey != null && !apiKey.isBlank()) {
            Optional<AiAnalysisResponse> geminiResult = callGemini(title, description, activeCategories, apiKey.trim());
            if (geminiResult.isPresent()) {
                return geminiResult.get();
            }
        }

        return ruleBasedAnalyze(title, description, activeCategories);
    }

    private Optional<AiAnalysisResponse> callGemini(
            String title,
            String description,
            List<IssueCategory> activeCategories,
            String apiKey
    ) {
        try {
            String categoryNames = activeCategories.stream()
                    .map(category -> category.getCategoryName())
                    .reduce((a, b) -> a + ", " + b)
                    .orElse("");

            String prompt = """
                    You are a municipal civic issue triage assistant for Fixora.
                    Analyze ONLY the civic issue title and description below.
                    Choose the single best category strictly from this exact list: [%s]
                    Choose priority strictly from: [LOW, MEDIUM, HIGH, URGENT]
                    Return valid JSON ONLY with keys:
                    {"suggestedCategory":"<exact category name>","suggestedPriority":"<LOW|MEDIUM|HIGH|URGENT>","confidence":<number between 0 and 1>,"explanation":"<short 1-2 sentence explanation>"}

                    Title: %s
                    Description: %s
                    """.formatted(categoryNames, sanitizePromptText(title), sanitizePromptText(description));

            Map<String, Object> body = Map.of(
                    "contents", List.of(Map.of("parts", List.of(Map.of("text", prompt)))),
                    "generationConfig", Map.of(
                            "temperature", 0.1,
                            "responseMimeType", "application/json"
                    )
            );

            String baseUrl = appProperties.getAi().getGeminiBaseUrl().replaceAll("/+$", "");
            String model = appProperties.getAi().getGeminiModel();
            URI endpoint = URI.create(baseUrl + "/v1beta/models/" + model + ":generateContent");

            HttpRequest request = HttpRequest.newBuilder(endpoint)
                    .timeout(Duration.ofMillis(Math.max(2000, appProperties.getAi().getTimeoutMs())))
                    .header("Content-Type", "application/json")
                    .header("x-goog-api-key", apiKey)
                    .POST(HttpRequest.BodyPublishers.ofString(objectMapper.writeValueAsString(body)))
                    .build();

            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() < 200 || response.statusCode() >= 300) {
                log.warn("Gemini API returned HTTP status {}; falling back to rule-based categorization.", response.statusCode());
                return Optional.empty();
            }

            return parseGeminiResponse(response.body(), activeCategories);
        } catch (Exception ex) {
            log.warn("Gemini API call failed ({}); falling back to rule-based categorization.", ex.getMessage());
            return Optional.empty();
        }
    }

    private Optional<AiAnalysisResponse> parseGeminiResponse(String rawBody, List<IssueCategory> activeCategories) {
        try {
            JsonNode root = objectMapper.readTree(rawBody);
            JsonNode textNode = root.path("candidates").path(0).path("content").path("parts").path(0).path("text");
            if (textNode.isMissingNode() || textNode.asString().isBlank()) {
                return Optional.empty();
            }

            String cleanedJson = stripCodeFences(textNode.asString());
            JsonNode aiJson = objectMapper.readTree(cleanedJson);

            String suggestedCategoryName = aiJson.path("suggestedCategory").asString("").trim();
            IssueCategory matchedCategory = activeCategories.stream()
                    .filter(c -> c.getCategoryName().equalsIgnoreCase(suggestedCategoryName))
                    .findFirst()
                    .orElse(null);

            if (matchedCategory == null) {
                log.warn("Gemini suggested unknown category '{}'; falling back to rule-based categorization.", suggestedCategoryName);
                return Optional.empty();
            }

            ComplaintPriority priority = parsePriority(aiJson.path("suggestedPriority").asString("MEDIUM"));
            if (priority == null) {
                return Optional.empty();
            }

            Double confidence = null;
            JsonNode confNode = aiJson.get("confidence");
            if (confNode != null && confNode.isNumber()) {
                double val = confNode.asDouble();
                if (val >= 0.0 && val <= 1.0) {
                    confidence = Math.round(val * 10000.0) / 10000.0;
                }
            }

            String explanation = aiJson.path("explanation").asString("").trim();
            if (explanation.isEmpty()) {
                explanation = "Categorized via Gemini AI based on issue description.";
            } else if (explanation.length() > 500) {
                explanation = explanation.substring(0, 497) + "...";
            }

            return Optional.of(new AiAnalysisResponse(
                    matchedCategory.getId(),
                    matchedCategory.getCategoryName(),
                    priority,
                    confidence,
                    explanation,
                    AiAnalysisSource.GEMINI
            ));
        } catch (Exception ex) {
            log.warn("Unable to parse Gemini JSON payload ({}); using rule-based fallback.", ex.getMessage());
            return Optional.empty();
        }
    }

    private AiAnalysisResponse ruleBasedAnalyze(
            String title,
            String description,
            List<IssueCategory> activeCategories
    ) {
        String combined = ((title != null ? title : "") + " " + (description != null ? description : ""))
                .toLowerCase(Locale.ROOT);

        IssueCategory suggestedCategory = matchCategoryByKeywords(combined, activeCategories);
        ComplaintPriority priority = determinePriorityByKeywords(combined);

        String explanation = "Rule-based triage matched '" + suggestedCategory.getCategoryName()
                + "' with " + priority + " priority using keyword heuristics.";

        return new AiAnalysisResponse(
                suggestedCategory.getId(),
                suggestedCategory.getCategoryName(),
                priority,
                null,
                explanation,
                AiAnalysisSource.RULE_BASED
        );
    }

    private IssueCategory matchCategoryByKeywords(String text, List<IssueCategory> activeCategories) {
        String targetCategoryName = null;
        if (containsAny(text, List.of("streetlight", "street light", "lamp", "dark road", "bulb", "pole light"))) {
            targetCategoryName = "Street Lighting";
        } else if (containsAny(text, List.of("electric", "junction box", "transformer", "wire", "cable", "power", "voltage", "shock"))) {
            targetCategoryName = "Electricity Problems";
        } else if (containsAny(text, List.of("water", "pipe", "leak", "tap", "supply", "valve", "pressure"))) {
            targetCategoryName = "Water Supply";
        } else if (containsAny(text, List.of("drain", "drainage", "stormwater", "sewer", "culvert", "waterlogging", "clogged"))) {
            targetCategoryName = "Drainage";
        } else if (containsAny(text, List.of("garbage", "waste", "trash", "bin", "dump", "sanitation", "litter", "collection"))) {
            targetCategoryName = "Waste Management";
        } else if (containsAny(text, List.of("pothole", "road", "asphalt", "pavement", "sidewalk", "footpath", "manhole", "bridge"))) {
            targetCategoryName = "Road Damage";
        }

        if (targetCategoryName != null) {
            String candidate = targetCategoryName;
            Optional<IssueCategory> found = activeCategories.stream()
                    .filter(c -> c.getCategoryName().equalsIgnoreCase(candidate))
                    .findFirst();
            if (found.isPresent()) {
                return found.get();
            }
        }
        return activeCategories.get(0);
    }

    private ComplaintPriority determinePriorityByKeywords(String text) {
        if (containsAny(text, URGENT_KEYWORDS)) {
            return ComplaintPriority.URGENT;
        }
        if (containsAny(text, HIGH_KEYWORDS)) {
            return ComplaintPriority.HIGH;
        }
        if (containsAny(text, LOW_KEYWORDS)) {
            return ComplaintPriority.LOW;
        }
        return ComplaintPriority.MEDIUM;
    }

    private boolean containsAny(String text, List<String> keywords) {
        for (String kw : keywords) {
            if (text.contains(kw)) {
                return true;
            }
        }
        return false;
    }

    private ComplaintPriority parsePriority(String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        try {
            return ComplaintPriority.valueOf(raw.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException ex) {
            return null;
        }
    }

    private String stripCodeFences(String text) {
        String trimmed = text.trim();
        if (trimmed.startsWith("```")) {
            int firstNewline = trimmed.indexOf('\n');
            if (firstNewline > 0) {
                trimmed = trimmed.substring(firstNewline + 1);
            }
            if (trimmed.endsWith("```")) {
                trimmed = trimmed.substring(0, trimmed.length() - 3);
            }
        }
        return trimmed.trim();
    }

    private String sanitizePromptText(String text) {
        if (text == null) {
            return "";
        }
        return text.replace("\r", " ").replace("\n", " ").trim();
    }
}
