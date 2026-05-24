package xyz.email2trip.model;

import edu.stanford.nlp.pipeline.CoreDocument;
import edu.stanford.nlp.pipeline.CoreEntityMention;
import edu.stanford.nlp.time.TimeAnnotations;
import edu.stanford.nlp.time.Timex;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;

public record TrainExtractionResult(
		String bookingCode,
		String passenger,
		List<TrainSegment> segments,
		RawTrainExtraction raw
) {

	private static final Locale ENGLISH = Locale.ENGLISH;
	private static final int MAX_ROUTE_SPAN = 420;

	public static TrainExtractionResult from(CoreDocument doc) {
		List<CoreEntityMention> entityMentions = doc.entityMentions();
		Set<String> trainStations = distinctEntityTextSetOfType(entityMentions, CustomEntityType.TRAIN_STATION);
		return new TrainExtractionResult(
				inferBookingCode(entityMentions),
				inferPassenger(entityMentions),
				inferSegments(entityMentions),
				new RawTrainExtraction(Set.of(), trainStations));
	}

	private static String inferBookingCode(List<CoreEntityMention> entityMentions) {
		for (CoreEntityMention entityMention : entityMentions) {
			if (CustomEntityType.TRAIN_TICKET_CODE.toString().equals(entityMention.entityType())) {
				return normalizeTrainTicketCode(entityMention.text());
			}
		}
		return null;
	}

	private static String normalizeTrainTicketCode(String value) {
		return value.trim().replaceAll("[\\s\\p{Zs}]+", " ");
	}

	private static List<TrainSegment> inferSegments(List<CoreEntityMention> entityMentions) {
		List<CoreEntityMention> stations = mentionsOfType(entityMentions, CustomEntityType.TRAIN_STATION).stream()
				.filter(TrainExtractionResult::isLikelyStationMention)
				.toList();
		List<TrainSegment> segments = new ArrayList<>();
		for (int originIndex = 0; originIndex + 1 < stations.size(); originIndex++) {
			CoreEntityMention origin = stations.get(originIndex);
			CoreEntityMention destination = nextDistinctStation(stations, originIndex);
			if (destination == null) {
				continue;
			}
			int routeSpan = destination.charOffsets().first - origin.charOffsets().second;
			if (routeSpan < 0 || routeSpan > MAX_ROUTE_SPAN) {
				continue;
			}
			TrainSegment segment = buildSegment(entityMentions, origin, destination);
			if (hasUsefulRouteData(segment)) {
				addOrReplaceRoute(segments, segment);
			}
		}
		segments.sort(Comparator
				.comparing(TrainSegment::departureDate, Comparator.nullsLast(String::compareTo))
				.thenComparing(TrainSegment::departureTime, Comparator.nullsLast(String::compareTo))
				.thenComparing(TrainSegment::originStation, Comparator.nullsLast(String::compareTo))
				.thenComparing(TrainSegment::destinationStation, Comparator.nullsLast(String::compareTo)));
		return List.copyOf(segments);
	}

	private static CoreEntityMention nextDistinctStation(List<CoreEntityMention> stations, int originIndex) {
		CoreEntityMention origin = stations.get(originIndex);
		for (int index = originIndex + 1; index < stations.size(); index++) {
			CoreEntityMention candidate = stations.get(index);
			if (!sameStation(origin, candidate)) {
				return candidate;
			}
		}
		return null;
	}

	private static TrainSegment buildSegment(
			List<CoreEntityMention> mentions,
			CoreEntityMention origin,
			CoreEntityMention destination) {
		String departureDate = bestDepartureDate(mentions, origin, destination);
		return new TrainSegment(
				null,
				normalizeStation(origin.text()),
				normalizeStation(destination.text()),
				departureDate,
				bestDepartureTime(mentions, origin, destination),
				departureDate,
				firstTimeAfterWithin(mentions, destination, 120));
	}

	private static String bestDepartureDate(List<CoreEntityMention> mentions, CoreEntityMention origin, CoreEntityMention destination) {
		String date = firstDateBetween(mentions, origin, destination);
		if (date != null) {
			return date;
		}
		date = firstDateAfterWithin(mentions, destination, 180);
		if (date != null) {
			return date;
		}
		return lastDateBeforeWithin(mentions, origin, 180);
	}

	private static String bestDepartureTime(List<CoreEntityMention> mentions, CoreEntityMention origin, CoreEntityMention destination) {
		String time = firstTimeBetween(mentions, origin, destination);
		if (time != null) {
			return time;
		}
		return firstTimeAfterWithin(mentions, origin, 120);
	}

	private static void addOrReplaceRoute(List<TrainSegment> segments, TrainSegment candidate) {
		for (int index = 0; index < segments.size(); index++) {
			TrainSegment existing = segments.get(index);
			if (sameRoute(existing, candidate)) {
				if (score(candidate) > score(existing)
						|| score(candidate) == score(existing) && reusesAnotherSegmentTime(segments, existing)) {
					segments.set(index, candidate);
				}
				return;
			}
			if (isReverseRoute(existing, candidate) && sharesAnyTime(existing, candidate)) {
				return;
			}
		}
		segments.add(candidate);
	}

	private static boolean reusesAnotherSegmentTime(List<TrainSegment> segments, TrainSegment segment) {
		if (segment.departureTime() == null) {
			return false;
		}
		for (TrainSegment other : segments) {
			if (other == segment || sameRoute(other, segment)) {
				continue;
			}
			if (segment.departureTime().equals(other.departureTime())
					|| segment.departureTime().equals(other.arrivalTime())) {
				return true;
			}
		}
		return false;
	}

	private static int score(TrainSegment segment) {
		int score = 0;
		if (segment.departureDate() != null) {
			score += 2;
		}
		if (segment.departureTime() != null) {
			score += 3;
		}
		if (segment.arrivalTime() != null) {
			score += 1;
		}
		return score;
	}

	private static boolean hasUsefulRouteData(TrainSegment segment) {
		return isPresent(segment.originStation())
				&& isPresent(segment.destinationStation())
				&& !segment.originStation().equalsIgnoreCase(segment.destinationStation())
				&& (segment.departureDate() != null || segment.departureTime() != null);
	}

	private static boolean sameRoute(TrainSegment left, TrainSegment right) {
		return safeEquals(left.originStation(), right.originStation())
				&& safeEquals(left.destinationStation(), right.destinationStation());
	}

	private static boolean isReverseRoute(TrainSegment left, TrainSegment right) {
		return safeEquals(left.originStation(), right.destinationStation())
				&& safeEquals(left.destinationStation(), right.originStation());
	}

	private static boolean sharesAnyTime(TrainSegment left, TrainSegment right) {
		Set<String> leftTimes = presentValues(left.departureTime(), left.arrivalTime());
		Set<String> rightTimes = presentValues(right.departureTime(), right.arrivalTime());
		return leftTimes.stream().anyMatch(rightTimes::contains);
	}

	private static Set<String> presentValues(String... values) {
		Set<String> present = new LinkedHashSet<>();
		for (String value : values) {
			if (isPresent(value)) {
				present.add(value);
			}
		}
		return present;
	}

	private static boolean sameStation(CoreEntityMention left, CoreEntityMention right) {
		return normalizeStation(left.text()).equalsIgnoreCase(normalizeStation(right.text()));
	}

	private static boolean isLikelyStationMention(CoreEntityMention station) {
		String text = normalizeStation(station.text());
		return isPresent(text) && text.chars().anyMatch(Character::isUpperCase);
	}

	private static String inferPassenger(List<CoreEntityMention> entityMentions) {
		CoreEntityMention personEntity = null;
		for (CoreEntityMention entityMention : entityMentions) {
			if (CustomEntityType.PERSON.toString().equals(entityMention.entityType())
					&& (personEntity == null || isBetterPassengerCandidate(entityMention, personEntity))) {
				personEntity = entityMention;
			}
		}
		return personEntity == null ? null : normalizePassenger(personEntity.text());
	}

	private static boolean isBetterPassengerCandidate(CoreEntityMention candidate, CoreEntityMention currentBest) {
		int candidateWordCount = wordCount(candidate.text());
		int currentBestWordCount = wordCount(currentBest.text());
		boolean candidateLooksLikeFullName = candidateWordCount >= 2;
		boolean currentBestLooksLikeFullName = currentBestWordCount >= 2;
		if (candidateLooksLikeFullName != currentBestLooksLikeFullName) {
			return candidateLooksLikeFullName;
		}
		return candidate.charOffsets().first < currentBest.charOffsets().first;
	}

	private static String firstDateBetween(List<CoreEntityMention> mentions, CoreEntityMention lowerBound, CoreEntityMention upperBound) {
		int lower = lowerBound.charOffsets().second;
		int upper = upperBound.charOffsets().first;
		for (CoreEntityMention mention : mentions) {
			if (isTemporal(mention) && mention.charOffsets().first >= lower && mention.charOffsets().first <= upper) {
				String date = normalizedDate(mention);
				if (date != null) {
					return date;
				}
			}
		}
		return null;
	}

	private static String firstDateAfterWithin(List<CoreEntityMention> mentions, CoreEntityMention lowerBound, int maxDistance) {
		int lower = lowerBound.charOffsets().second;
		for (CoreEntityMention mention : mentions) {
			if (isTemporal(mention)
					&& mention.charOffsets().first >= lower
					&& mention.charOffsets().first - lower <= maxDistance) {
				String date = normalizedDate(mention);
				if (date != null) {
					return date;
				}
			}
		}
		return null;
	}

	private static String lastDateBeforeWithin(List<CoreEntityMention> mentions, CoreEntityMention upperBound, int maxDistance) {
		int upper = upperBound.charOffsets().first;
		String lastDate = null;
		for (CoreEntityMention mention : mentions) {
			if (isTemporal(mention)
					&& mention.charOffsets().second <= upper
					&& upper - mention.charOffsets().second <= maxDistance) {
				String date = normalizedDate(mention);
				if (date != null) {
					lastDate = date;
				}
			}
		}
		return lastDate;
	}

	private static String firstTimeBetween(List<CoreEntityMention> mentions, CoreEntityMention lowerBound, CoreEntityMention upperBound) {
		int lower = lowerBound.charOffsets().second;
		int upper = upperBound.charOffsets().first;
		for (CoreEntityMention mention : mentions) {
			if (CustomEntityType.TIME.toString().equals(mention.entityType())
					&& mention.charOffsets().first >= lower
					&& mention.charOffsets().first <= upper) {
				return normalizedTime(mention);
			}
		}
		return null;
	}

	private static String firstTimeAfterWithin(List<CoreEntityMention> mentions, CoreEntityMention lowerBound, int maxDistance) {
		int lower = lowerBound.charOffsets().second;
		for (CoreEntityMention mention : mentions) {
			if (CustomEntityType.TIME.toString().equals(mention.entityType())
					&& mention.charOffsets().first >= lower
					&& mention.charOffsets().first - lower <= maxDistance) {
				return normalizedTime(mention);
			}
		}
		return null;
	}

	private static String normalizedDate(CoreEntityMention entityMention) {
		String value = normalizedTemporalValue(entityMention);
		if (value == null) {
			return null;
		}
		if (value.matches("XX\\d{2}-\\d{2}-\\d{2}")) {
			return "20" + value.substring(2);
		}
		if (value.matches("\\d{4}-\\d{2}-\\d{2}T\\d{2}:\\d{2}(:\\d{2})?")) {
			return value.substring(0, 10);
		}
		return value.matches("\\d{4}-\\d{2}-\\d{2}") ? value : null;
	}

	private static String normalizedTime(CoreEntityMention entityMention) {
		String value = normalizedTemporalValue(entityMention);
		if (value == null) {
			return normalizeTime(entityMention.text());
		}
		if (value.startsWith("T")) {
			return normalizeTime(value.substring(1));
		}
		if (value.matches("\\d{4}-\\d{2}-\\d{2}T\\d{2}:\\d{2}(:\\d{2})?")) {
			return value.substring(value.indexOf('T') + 1, value.indexOf('T') + 6);
		}
		return normalizeTime(value);
	}

	private static String normalizedTemporalValue(CoreEntityMention entityMention) {
		Timex timex = entityMention.coreMap().get(TimeAnnotations.TimexAnnotation.class);
		return timex == null || timex.value() == null || timex.value().isBlank() ? null : timex.value();
	}

	private static String normalizeTime(String value) {
		if (!isPresent(value)) {
			return null;
		}
		String trimmed = value.trim().toUpperCase(ENGLISH).replaceAll("\\s+", " ");
		List<DateTimeFormatter> formatters = List.of(
				DateTimeFormatter.ofPattern("H:mm:ss", ENGLISH),
				DateTimeFormatter.ofPattern("H:mm", ENGLISH),
				DateTimeFormatter.ofPattern("h:mm a", ENGLISH));
		for (DateTimeFormatter formatter : formatters) {
			try {
				return LocalTime.parse(trimmed, formatter).format(DateTimeFormatter.ofPattern("HH:mm"));
			} catch (DateTimeParseException ignored) {
				// Try next formatter.
			}
		}
		return null;
	}

	private static boolean isTemporal(CoreEntityMention mention) {
		return CustomEntityType.DATE.toString().equals(mention.entityType())
				|| CustomEntityType.TIME.toString().equals(mention.entityType());
	}

	private static List<CoreEntityMention> mentionsOfType(List<CoreEntityMention> mentions, CustomEntityType entityType) {
		return mentions.stream()
				.filter(mention -> entityType.toString().equals(mention.entityType()))
				.toList();
	}

	private static Set<String> distinctEntityTextSetOfType(List<CoreEntityMention> entityMentions, CustomEntityType entityType) {
		return entityMentions.stream()
				.filter(entityMention -> entityType.toString().equals(entityMention.entityType()))
				.map(CoreEntityMention::text)
				.collect(Collectors.toCollection(LinkedHashSet::new));
	}

	private static String normalizeStation(String value) {
		return value
				.replaceAll("\\bGl\\.\\s*\\d+(?:-\\d+)?\\b", "")
				.replaceAll("\\s*,\\s*$", "")
				.trim()
				.replaceAll("\\s+", " ");
	}

	private static String normalizePassenger(String value) {
		String passenger = value.trim().replaceAll("\\s+", " ");
		return passenger.equals(passenger.toUpperCase(ENGLISH)) ? titleCase(passenger) : passenger;
	}

	private static String titleCase(String value) {
		StringBuilder result = new StringBuilder();
		for (String word : value.split("\\s+")) {
			if (!result.isEmpty()) {
				result.append(' ');
			}
			result.append(word.substring(0, 1).toUpperCase(ENGLISH));
			if (word.length() > 1) {
				result.append(word.substring(1).toLowerCase(ENGLISH));
			}
		}
		return result.toString();
	}

	private static int wordCount(String value) {
		return isPresent(value) ? value.trim().split("\\s+").length : 0;
	}

	private static boolean isPresent(String value) {
		return value != null && !value.isBlank();
	}

	private static boolean safeEquals(String left, String right) {
		return left == null || right == null ? left == right : left.equalsIgnoreCase(right);
	}

	public record TrainSegment(
			String trainNumber,
			String originStation,
			String destinationStation,
			String departureDate,
			String departureTime,
			String arrivalDate,
			String arrivalTime
	) {
	}

	public record RawTrainExtraction(
			Set<String> trainNumbers,
			Set<String> trainStations
	) {
	}
}
