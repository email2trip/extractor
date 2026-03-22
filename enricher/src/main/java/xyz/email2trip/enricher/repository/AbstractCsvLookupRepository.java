package xyz.email2trip.enricher.repository;

import java.io.InputStream;
import java.util.Map;
import java.util.Optional;

public abstract class AbstractCsvLookupRepository<T> {

    private final Map<String, T> recordsByCode;

    protected AbstractCsvLookupRepository(Map<String, T> recordsByCode) {
        this.recordsByCode = Map.copyOf(recordsByCode);
    }

    protected Optional<T> findRecordByCode(String code) {
        return Optional.ofNullable(recordsByCode.get(normalizeCode(code)));
    }

    protected static InputStream openClasspathResource(Class<?> resourceOwner, String resourcePath) {
        InputStream inputStream = resourceOwner.getClassLoader().getResourceAsStream(resourcePath);
        if (inputStream == null) {
            throw new IllegalStateException("Resource not found in classpath: " + resourcePath);
        }
        return inputStream;
    }

    protected static String normalizeCode(String value) {
        String normalized = cleanValue(value);
        if (normalized == null || normalized.isBlank()) {
            return null;
        }
        return normalized.toUpperCase();
    }

    protected static String cleanValue(String value) {
        if (value == null) {
            return null;
        }
        String normalized = value.trim();
        if (normalized.isEmpty() || "\\N".equals(normalized)) {
            return null;
        }
        return normalized;
    }

}
