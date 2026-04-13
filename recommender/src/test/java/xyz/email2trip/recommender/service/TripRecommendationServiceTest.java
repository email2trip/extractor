package xyz.email2trip.recommender.service;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class TripRecommendationServiceTest {

    @Test
    void shouldReplaceParenthesisWhenClosingAnArrayOutsideStrings() {
        String malformedJson = """
                {
                  "itinerary": [
                    {
                      "day": 1,
                      "places": [
                        {
                          "name": "CN Tower",
                          "description": "Panoramic city views.",
                          "category": "NATURE"
                        }
                      )
                    }
                  ]
                }
                """;

        String expectedJson = """
                {
                  "itinerary": [
                    {
                      "day": 1,
                      "places": [
                        {
                          "name": "CN Tower",
                          "description": "Panoramic city views.",
                          "category": "NATURE"
                        }
                      ]
                    }
                  ]
                }
                """;

        assertEquals(expectedJson, TripRecommendationService.sanitizeMalformedJson(malformedJson));
    }

    @Test
    void shouldNotChangeParenthesisInsideStrings() {
        String validJson = """
                {
                  "itinerary": [
                    {
                      "day": 1,
                      "summary": "Visit the tower (if the weather is clear)."
                    }
                  ]
                }
                """;

        assertEquals(validJson, TripRecommendationService.sanitizeMalformedJson(validJson));
    }

}
