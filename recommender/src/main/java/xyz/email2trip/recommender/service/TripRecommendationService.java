package xyz.email2trip.recommender.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.converter.BeanOutputConverter;
import xyz.email2trip.api.RecommendationDay;
import xyz.email2trip.api.RecommendationPlace;
import xyz.email2trip.api.TripRecommendationRequest;
import xyz.email2trip.api.TripRecommendationResponse;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;

public class TripRecommendationService {

    private static final Logger LOGGER = LoggerFactory.getLogger(TripRecommendationService.class);
    private static final String SYSTEM_PROMPT_TEMPLATE_RESOURCE = "recommendation-system-prompt.txt";
    private static final String PROMPT_TEMPLATE_RESOURCE = "recommendation-prompt.txt";
    private static final int MIN_DAYS = 1;
    private static final int MAX_DAYS = 7;
    private static final int MAX_ATTEMPTS = 3;

    private final ChatClient chatClient;
    private final BeanOutputConverter<TripRecommendationResponse> outputConverter;
    private final String systemPromptTemplate;
    private final String promptTemplate;

    public TripRecommendationService(ChatClient.Builder chatClientBuilder) {
        this.chatClient = chatClientBuilder.build();
        this.outputConverter = new BeanOutputConverter<>(TripRecommendationResponse.class);
        this.systemPromptTemplate = loadTemplate(SYSTEM_PROMPT_TEMPLATE_RESOURCE);
        this.promptTemplate = loadPromptTemplate();
    }

    public TripRecommendationResponse recommend(TripRecommendationRequest request) {
        validate(request);
        IllegalStateException lastValidationError = null;

        for (int attempt = 1; attempt <= MAX_ATTEMPTS; attempt++) {
            String response = recommendRawJson(request, attempt);
            TripRecommendationResponse recommendation = normalize(outputConverter.convert(response), request);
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
        return recommendRawJson(request, 1);
    }

    private String recommendRawJson(TripRecommendationRequest request, int attempt) {
        String userPrompt = buildPrompt(request);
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

    private String buildPrompt(TripRecommendationRequest request) {
        return promptTemplate
                .replace("{{city}}", request.city())
                .replace("{{country}}", request.country())
                .replace("{{days}}", String.valueOf(request.days()))
                .replace("{{format}}", outputConverter.getFormat());
    }

    private TripRecommendationResponse normalize(
            TripRecommendationResponse recommendation,
            TripRecommendationRequest request
    ) {
        if (recommendation == null || recommendation.itinerary() == null || recommendation.itinerary().isEmpty()) {
            throw new IllegalStateException("The model returned an empty recommendation itinerary.");
        }
        return new TripRecommendationResponse(
                request.city(),
                request.country(),
                request.days(),
                recommendation.itinerary()
        );
    }

    private void validateRecommendation(TripRecommendationResponse recommendation, TripRecommendationRequest request) {
        if (recommendation.itinerary().size() != request.days()) {
            throw new IllegalStateException("The model returned an itinerary with an unexpected number of days.");
        }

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
            }
        }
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

}
