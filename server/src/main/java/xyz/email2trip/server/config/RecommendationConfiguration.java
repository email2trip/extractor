package xyz.email2trip.server.config;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import xyz.email2trip.recommender.service.TripRecommendationService;

@Configuration
public class RecommendationConfiguration {

    @Bean
    TripRecommendationService tripRecommendationService(ChatClient.Builder chatClientBuilder) {
        return new TripRecommendationService(chatClientBuilder);
    }

}
