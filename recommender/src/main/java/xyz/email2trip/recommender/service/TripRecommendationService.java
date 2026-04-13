package xyz.email2trip.recommender.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.converter.BeanOutputConverter;
import xyz.email2trip.api.Interest;
import xyz.email2trip.api.RecommendationDay;
import xyz.email2trip.api.RecommendationPlace;
import xyz.email2trip.api.TripRecommendationRequest;
import xyz.email2trip.api.TripRecommendationResponse;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

public class TripRecommendationService {

    private static final Logger LOGGER = LoggerFactory.getLogger(TripRecommendationService.class);
    private static final String SYSTEM_PROMPT_TEMPLATE_RESOURCE = "recommendation-system-prompt.txt";
    private static final String PROMPT_TEMPLATE_RESOURCE = "recommendation-prompt.txt";
    private static final int MIN_DAYS = 1;
    private static final int MAX_DAYS = 7;
    private static final int MAX_ATTEMPTS = 3;

    private final ChatClient chatClient;
    private final BeanOutputConverter<ModelTripRecommendationResponse> outputConverter;
    private final String systemPromptTemplate;
    private final String promptTemplate;

    public TripRecommendationService(ChatClient.Builder chatClientBuilder) {
        this.chatClient = chatClientBuilder.build();
        this.outputConverter = new BeanOutputConverter<>(ModelTripRecommendationResponse.class);
        this.systemPromptTemplate = loadTemplate(SYSTEM_PROMPT_TEMPLATE_RESOURCE);
        this.promptTemplate = loadPromptTemplate();
    }

    public TripRecommendationResponse recommend(TripRecommendationRequest request) {
        validate(request);
        IllegalStateException lastValidationError = null;

        for (int attempt = 1; attempt <= MAX_ATTEMPTS; attempt++) {
            String response = recommendRawJson(request, attempt, lastValidationError);
            // En algunas pruebas la LLM retornaba un JSON con un caracter incorrecto, como ) en vez de ]
            // Se trata de sanitizarlo ya que es un error de un solo caracter
            String sanitizedResponse = sanitizeMalformedJson(response);
            if (!response.equals(sanitizedResponse)) {
                LOGGER.warn("Sanitized malformed recommendation JSON response on attempt {} for {}, {}",
                        attempt, request.city(), request.country());
            }
            TripRecommendationResponse recommendation = normalize(outputConverter.convert(sanitizedResponse), request);
            try {
                validateRecommendation(recommendation, request);
                return recommendation;
            } catch (IllegalStateException validationError) {
                LOGGER.warn("Recommendation validation failed on attempt {} for {}, {}: {}",
                        attempt, request.city(), request.country(), validationError.getMessage());
                lastValidationError = validationError;
            }
        }

        throw lastValidationError == null
                ? new IllegalStateException("The model returned an invalid recommendation itinerary.")
                : lastValidationError;
    }

    public String recommendRawJson(TripRecommendationRequest request) {
        validate(request);
        return recommendRawJson(request, 1, null);
    }

    private String recommendRawJson(TripRecommendationRequest request, int attempt, IllegalStateException lastValidationError) {
        String userPrompt = buildPrompt(request, lastValidationError);
        LOGGER.info("""
                === RECOMMENDATION SYSTEM PROMPT START ===
                {}
                === RECOMMENDATION SYSTEM PROMPT END ===
                === RECOMMENDATION USER PROMPT START ===
                {}
                === RECOMMENDATION USER PROMPT END ===
                """, systemPromptTemplate, userPrompt);

        String response = chatClient.prompt()
                .system(systemPromptTemplate)
                .user(userPrompt)
                .call()
                .content();

        LOGGER.info("""
                === RECOMMENDATION RAW RESPONSE START ===
                attempt: {}
                city: {}
                country: {}
                {}
                === RECOMMENDATION RAW RESPONSE END ===
                """, attempt, request.city(), request.country(), response);

        return response;
    }

    private void validate(TripRecommendationRequest request) {
        if (request == null) {
            throw new IllegalArgumentException("The recommendation request cannot be null.");
        }
        if (request.city() == null || request.city().isBlank()) {
            throw new IllegalArgumentException("The destination city cannot be empty.");
        }
        if (request.country() == null || request.country().isBlank()) {
            throw new IllegalArgumentException("The destination country cannot be empty.");
        }
        if (request.days() < MIN_DAYS || request.days() > MAX_DAYS) {
            throw new IllegalArgumentException("The number of recommendation days must be between 1 and 7.");
        }
    }

    private String buildPrompt(TripRecommendationRequest request, IllegalStateException lastValidationError) {
        String validationFeedback = "";
        if (lastValidationError != null) {
            validationFeedback = """

                    Correction:
                    - The previous answer was invalid: %s
                    - Regenerate the full itinerary.
                    - Every day must contain exactly 3 places.
                    - Do not return only 1 or 2 places for any day.
                    """.formatted(lastValidationError.getMessage());
        }

        return promptTemplate
                .replace("{{city}}", request.city())
                .replace("{{country}}", request.country())
                .replace("{{days}}", String.valueOf(request.days()))
                .replace("{{interests}}", formatInterestLabels(request.interests()))
                .replace("{{allowedCategories}}", formatAllowedCategories())
                .replace("{{validationFeedback}}", validationFeedback)
                .replace("{{format}}", outputConverter.getFormat());
    }

    private String formatInterestLabels(List<Interest> interests) {
        if (interests == null || interests.isEmpty()) {
            return "No explicit user interests provided.";
        }

        return interests.stream()
                .map(Interest::label)
                .collect(Collectors.joining(", "));
    }

    private String formatAllowedCategories() {
        return java.util.Arrays.stream(Interest.values())
                .map(Enum::name)
                .collect(Collectors.joining(", ")) + ", NONE";
    }

    static String sanitizeMalformedJson(String response) {
        if (response == null || response.isBlank()) {
            return response;
        }

        StringBuilder sanitized = new StringBuilder(response.length());
        boolean insideString = false;
        boolean escaping = false;
        int openArrays = 0;
        boolean modified = false;

        for (int index = 0; index < response.length(); index++) {
            char current = response.charAt(index);

            if (escaping) {
                sanitized.append(current);
                escaping = false;
                continue;
            }

            if (insideString && current == '\\') {
                sanitized.append(current);
                escaping = true;
                continue;
            }

            if (current == '"') {
                insideString = !insideString;
                sanitized.append(current);
                continue;
            }

            if (!insideString) {
                if (current == '[') {
                    openArrays++;
                } else if (current == ']') {
                    if (openArrays > 0) {
                        openArrays--;
                    }
                } else if (current == ')' && openArrays > 0) {
                    current = ']';
                    openArrays--;
                    modified = true;
                }
            }

            sanitized.append(current);
        }

        return modified ? sanitized.toString() : response;
    }

    private TripRecommendationResponse normalize(
            ModelTripRecommendationResponse recommendation,
            TripRecommendationRequest request
    ) {
        if (recommendation == null || recommendation.itinerary() == null || recommendation.itinerary().isEmpty()) {
            throw new IllegalStateException("The model returned an empty recommendation itinerary.");
        }
        return new TripRecommendationResponse(
                request.city(),
                request.country(),
                request.days(),
                recommendation.itinerary().stream()
                        .map(day -> new RecommendationDay(
                                day.day(),
                                day.title(),
                                day.summary(),
                                day.places().stream()
                                        .map(place -> new RecommendationPlace(
                                                place.name(),
                                                place.description(),
                                                place.category()
                                        ))
                                        .toList()
                        ))
                        .toList()
        );
    }

    private void validateRecommendation(TripRecommendationResponse recommendation, TripRecommendationRequest request) {
        if (recommendation.itinerary().size() != request.days()) {
            throw new IllegalStateException("The model returned an itinerary with an unexpected number of days.");
        }

        Set<String> allowedCategories = allowedCategories();

        for (RecommendationDay day : recommendation.itinerary()) {
            List<RecommendationPlace> places = day.places();
            if (places == null || places.isEmpty()) {
                throw new IllegalStateException("The model returned a day without places.");
            }
            if (places.size() < 3 || places.size() > 5) {
                throw new IllegalStateException("The model returned a day with an invalid number of places.");
            }
            for (RecommendationPlace place : places) {
                if (place.name() == null || place.name().isBlank()) {
                    throw new IllegalStateException("The model returned a place without a name.");
                }
                if (place.description() == null || place.description().isBlank()) {
                    throw new IllegalStateException("The model returned a place without a description.");
                }
                String category = place.category();
                if (category == null || category.isBlank()) {
                    throw new IllegalStateException("The model returned a place without a category.");
                }
                if (!allowedCategories.contains(category)) {
                    throw new IllegalStateException("The model returned a place with an unexpected category.");
                }
            }
        }
    }

    private Set<String> allowedCategories() {
        Set<String> allowed = new LinkedHashSet<>();
        java.util.Arrays.stream(Interest.values())
                .map(Enum::name)
                .forEach(allowed::add);
        allowed.add("NONE");
        return allowed;
    }

    private String loadPromptTemplate() {
        return loadTemplate(PROMPT_TEMPLATE_RESOURCE);
    }

    private String loadTemplate(String resourceName) {
        try (InputStream inputStream = TripRecommendationService.class.getClassLoader()
                .getResourceAsStream(resourceName)) {
            if (inputStream == null) {
                throw new IllegalStateException("Prompt template not found: " + resourceName);
            }
            return new String(inputStream.readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException exception) {
            throw new IllegalStateException("Failed to load prompt template: " + resourceName, exception);
        }
    }

    private record ModelTripRecommendationResponse(
            List<ModelRecommendationDay> itinerary
    ) {
    }

    private record ModelRecommendationDay(
            int day,
            String title,
            String summary,
            List<ModelRecommendationPlace> places
    ) {
    }

    private record ModelRecommendationPlace(
            String name,
            String description,
            String category
    ) {
    }

}
