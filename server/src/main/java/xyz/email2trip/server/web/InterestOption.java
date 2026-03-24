package xyz.email2trip.server.web;

import xyz.email2trip.api.Interest;

public record InterestOption(
        Interest interest,
        String label,
        String emoji,
        String badgeClasses,
        String cardClasses
) {
}
