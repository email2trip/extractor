package xyz.email2trip.server.web;

import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import xyz.email2trip.api.ExtractionResponse;
import xyz.email2trip.server.service.ExtractionApplicationService;

import java.io.IOException;

@RestController
@RequestMapping("/api/extractions")
public class ExtractionController {

    private final ExtractionApplicationService extractionApplicationService;

    public ExtractionController(ExtractionApplicationService extractionApplicationService) {
        this.extractionApplicationService = extractionApplicationService;
    }

    @PostMapping(path = "/eml", consumes = MediaType.MULTIPART_FORM_DATA_VALUE, produces = MediaType.APPLICATION_JSON_VALUE)
    public ExtractionResponse extractEml(@RequestParam("file") MultipartFile file) throws IOException {
        return extractionApplicationService.extractFromEml(file);
    }

}
