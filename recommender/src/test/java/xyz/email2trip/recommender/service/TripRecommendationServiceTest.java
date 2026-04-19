package xyz.email2trip.recommender.service;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class TripRecommendationServiceTest {

    @Test
    void shouldReplaceParenthesesWhenClosingAnArrayOutsideStrings() {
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
    void shouldNotChangeParenthesesInsideStrings() {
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

    @Test
    void shouldReplaceOpeningParenthesesWhenOpeningAnArrayOutsideStrings() {
        String malformedJson = """
                {
                  "itinerary": (
                    {
                      "day": 1,
                      "places": (
                        {
                          "name": "CN Tower"
                        }
                      ]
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
                          "name": "CN Tower"
                        }
                      ]
                    }
                  ]
                }
                """;
        assertEquals(expectedJson, TripRecommendationService.sanitizeMalformedJson(malformedJson));
    }

    @Test
    void shouldReplaceMalformedParenthesisInNestedArraysOutsideStrings() {
        String malformedJson = """
                {
                  "itinerary": [
                    {
                      "day": 1,
                      "options": [
                        [
                          "A",
                          "B"
                        ),
                        (
                          "C",
                          "D"
                        ]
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
                      "options": [
                        [
                          "A",
                          "B"
                        ],
                        [
                          "C",
                          "D"
                        ]
                      ]
                    }
                  ]
                }
                """;
        assertEquals(expectedJson, TripRecommendationService.sanitizeMalformedJson(malformedJson));
    }

    @Test
    void shouldReplaceMultipleConsecutiveMalformedParenthesisOutsideStrings() {
        String malformedJson = """
                {
                  "matrix": ((
                    (
                      1,
                      2
                    )),
                    (
                      3,
                      4
                    ))
                  ))
                }
                """;
        String expectedJson = """
                {
                  "matrix": [[
                    [
                      1,
                      2
                    ]],
                    [
                      3,
                      4
                    ]]
                  ]]
                }
                """;
        assertEquals(expectedJson, TripRecommendationService.sanitizeMalformedJson(malformedJson));
    }

    @Test
    void shouldNotBreakOnEscapedQuotesWithinStrings() {
        String validJson = """
                {
                  "itinerary": [
                    {
                      "day": 1,
                      "summary": "He said \\"(optional)\\" and left."
                    }
                  ]
                }
                """;
        assertEquals(validJson, TripRecommendationService.sanitizeMalformedJson(validJson));
    }

    @Test
    void shouldReplaceOpeningParenthesisWhenArrayIsOpenOutsideStrings() {
        String malformedJson = """
                {
                  "itinerary": [
                    (
                      {
                        "day": 1
                      }
                    ]
                }
                """;
        String expectedJson = """
                {
                  "itinerary": [
                    [
                      {
                        "day": 1
                      }
                    ]
                }
                """;
        assertEquals(expectedJson, TripRecommendationService.sanitizeMalformedJson(malformedJson));
    }

    @Test
    void shouldHandleMultipleMalformedCharactersInSequence() {
        String malformedJson = """
                {
                  "itinerary": [
                    (
                      {
                        "day": 1,
                        "places": [
                          {
                            "name": "CN Tower"
                          }
                        )
                      }
                    )
                }
                """;
        String expectedJson = """
                {
                  "itinerary": [
                    [
                      {
                        "day": 1,
                        "places": [
                          {
                            "name": "CN Tower"
                          }
                        ]
                      }
                    ]
                }
                """;
        assertEquals(expectedJson, TripRecommendationService.sanitizeMalformedJson(malformedJson));
    }

    @Test
    void shouldRemainStableWhenArrayClosingsAreMisaligned() {
        String malformedJson = """
                {
                  "itinerary": ]
                    {
                      "day": 1
                    }
                  )
                }
                """;
        String expectedJson = """
                {
                  "itinerary": ]
                    {
                      "day": 1
                    }
                  ]
                }
                """;
        assertEquals(expectedJson, TripRecommendationService.sanitizeMalformedJson(malformedJson));
    }

}
