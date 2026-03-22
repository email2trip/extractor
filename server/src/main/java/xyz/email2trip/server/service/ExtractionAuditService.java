package xyz.email2trip.server.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;
import xyz.email2trip.api.ExtractionResponse;

import java.nio.charset.StandardCharsets;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.UUID;

@Service
public class ExtractionAuditService {

    private static final Logger AUDIT_LOGGER = LoggerFactory.getLogger("xyz.email2trip.server.audit");
    private static final Logger LOGGER = LoggerFactory.getLogger(ExtractionAuditService.class);
    private static final DateTimeFormatter TIMESTAMP_FORMATTER = DateTimeFormatter.ISO_OFFSET_DATE_TIME;

    private final ObjectMapper objectMapper;

    public ExtractionAuditService(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    public void logSuccess(String originalFilename, byte[] emlBytes, ExtractionResponse response) {
        logEntry(originalFilename, emlBytes, serializeResponse(response), "SUCCESS", null);
    }

    public void logFailure(String originalFilename, byte[] emlBytes, Exception exception) {
        logEntry(originalFilename, emlBytes, null, "ERROR", exception);
    }

    private void logEntry(
            String originalFilename,
            byte[] emlBytes,
            String responseJson,
            String outcome,
            Exception exception
    ) {
        try {
            String requestId = UUID.randomUUID().toString();
            String filename = normalizeFilename(originalFilename);
            String emlContent = new String(emlBytes, StandardCharsets.ISO_8859_1);
            StringBuilder auditEntry = new StringBuilder(512 + emlContent.length());
            auditEntry.append("=== EXTRACTION AUDIT START ===\n");
            auditEntry.append("timestamp: ").append(TIMESTAMP_FORMATTER.format(ZonedDateTime.now())).append('\n');
            auditEntry.append("requestId: ").append(requestId).append('\n');
            auditEntry.append("filename: ").append(filename).append('\n');
            auditEntry.append("outcome: ").append(outcome).append('\n');
            auditEntry.append("--- EML RAW START ---\n");
            auditEntry.append(emlContent);
            if (!emlContent.endsWith("\n")) {
                auditEntry.append('\n');
            }
            auditEntry.append("--- EML RAW END ---\n");
            if (responseJson != null) {
                auditEntry.append("--- RESPONSE JSON START ---\n");
                auditEntry.append(responseJson).append('\n');
                auditEntry.append("--- RESPONSE JSON END ---\n");
            }
            if (exception != null) {
                auditEntry.append("--- ERROR START ---\n");
                auditEntry.append(exception.getClass().getName()).append(": ").append(exception.getMessage()).append('\n');
                auditEntry.append("--- ERROR END ---\n");
            }
            auditEntry.append("=== EXTRACTION AUDIT END ===");
            AUDIT_LOGGER.info(auditEntry.toString());
        } catch (Exception auditException) {
            LOGGER.warn("Failed to write extraction audit log for {}", normalizeFilename(originalFilename), auditException);
        }
    }

    private String serializeResponse(ExtractionResponse response) {
        try {
            return objectMapper.writerWithDefaultPrettyPrinter().writeValueAsString(response);
        } catch (JacksonException exception) {
            throw new IllegalStateException("Failed to serialize extraction response for audit log", exception);
        }
    }

    private String normalizeFilename(String originalFilename) {
        return originalFilename == null || originalFilename.isBlank() ? "uploaded.eml" : originalFilename;
    }

}
