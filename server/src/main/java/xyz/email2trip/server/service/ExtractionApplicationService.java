package xyz.email2trip.server.service;

import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import xyz.email2trip.api.ExtractionResponse;
import xyz.email2trip.api.TripEnrichment;
import xyz.email2trip.enricher.service.TripEnrichmentService;
import xyz.email2trip.pipeline.FlightExtractionService;
import xyz.email2trip.pipeline.FlightPipelineResult;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

@Service
public class ExtractionApplicationService {

    private final ExtractionAuditService extractionAuditService;
    private final TripEnrichmentService tripEnrichmentService;

    public ExtractionApplicationService(
            ExtractionAuditService extractionAuditService,
            TripEnrichmentService tripEnrichmentService
    ) {
        this.extractionAuditService = extractionAuditService;
        this.tripEnrichmentService = tripEnrichmentService;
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
            TripEnrichment enrichment = tripEnrichmentService.enrich(pipelineResult.extraction());
            ExtractionResponse response = ExtractionResponse.from(pipelineResult, enrichment);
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
