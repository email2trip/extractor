package xyz.email2trip.recommender.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import xyz.email2trip.api.TripRecommendationRequest;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;

@SpringBootTest(
        classes = TripRecommendationServiceIntegrationTest.TestConfiguration.class
)
@EnabledIfEnvironmentVariable(named = "RUN_OLLAMA_TESTS", matches = "(?i)true")
class TripRecommendationServiceIntegrationTest {

    private static final Logger LOGGER = LoggerFactory.getLogger(TripRecommendationServiceIntegrationTest.class);

    @Autowired
    private TripRecommendationService tripRecommendationService;

    @Test
    void shouldPrintRawJsonRecommendationForMontreal() {
        String response = tripRecommendationService.recommendRawJson(
                new TripRecommendationRequest("Montreal", "Canada", 3)
        );

        assertNotNull(response);
        assertFalse(response.isBlank());

        LOGGER.info("=== RAW RECOMMENDATION JSON START ===\n{}\n=== RAW RECOMMENDATION JSON END ===", response);
    }

    @Configuration
    @EnableAutoConfiguration
    static class TestConfiguration {

        @Bean
        TripRecommendationService tripRecommendationService(ChatClient.Builder chatClientBuilder) {
            return new TripRecommendationService(chatClientBuilder);
        }

    }

}
