package xyz.email2trip.server.service;

import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import xyz.email2trip.api.ExtractionResponse;
import xyz.email2trip.pipeline.FlightExtractionService;
import xyz.email2trip.pipeline.FlightPipelineResult;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

@Service
public class ExtractionApplicationService {

    private final ExtractionAuditService extractionAuditService;

    public ExtractionApplicationService(ExtractionAuditService extractionAuditService) {
        this.extractionAuditService = extractionAuditService;
    }

    public ExtractionResponse extractFromEml(MultipartFile file) throws IOException {
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("The uploaded .eml file cannot be empty.");
        }
        byte[] emlBytes = file.getBytes();
        Path tempFile = Files.createTempFile("extractor-upload-", ".eml");
        try {
            Files.write(tempFile, emlBytes);
            FlightPipelineResult pipelineResult = FlightExtractionService.extractFromEml(tempFile);
            ExtractionResponse response = ExtractionResponse.from(pipelineResult);
            extractionAuditService.logSuccess(file.getOriginalFilename(), emlBytes, response);
            return response;
        } catch (Exception exception) {
            extractionAuditService.logFailure(file.getOriginalFilename(), emlBytes, exception);
            throw exception;
        } finally {
            Files.deleteIfExists(tempFile);
        }
    }

}
