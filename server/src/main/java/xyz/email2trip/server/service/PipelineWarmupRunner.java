package xyz.email2trip.server.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;
import xyz.email2trip.pipeline.FlightExtractionService;
import xyz.email2trip.pipeline.TrainExtractionService;

@Component
public class PipelineWarmupRunner implements ApplicationRunner {

    private static final Logger LOGGER = LoggerFactory.getLogger(PipelineWarmupRunner.class);

    @Override
    public void run(ApplicationArguments args) {
        warmUpFlightPipeline();
        warmUpTrainPipeline();
    }

    private void warmUpFlightPipeline() {
        long startedAt = System.currentTimeMillis();
        FlightExtractionService.extractFromText("Booking reference 1ABCDE Flight AC8633 from LGA to YUL on 17 Jul 2022 at 08:35.");
        LOGGER.info("Flight pipeline warmed up in {} ms", System.currentTimeMillis() - startedAt);
    }

    private void warmUpTrainPipeline() {
        long startedAt = System.currentTimeMillis();
        TrainExtractionService.extractFromText("Wien Hbf to München Hbf Sunday, December 21, 2025 06:28.");
        LOGGER.info("Train pipeline warmed up in {} ms", System.currentTimeMillis() - startedAt);
    }

}
