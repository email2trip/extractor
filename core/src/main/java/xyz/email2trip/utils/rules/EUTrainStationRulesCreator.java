package xyz.email2trip.utils.rules;

import java.nio.file.Path;

public class EUTrainStationRulesCreator extends TrainStationRulesCreator {

    private static final Path DEFAULT_INPUT =
            Path.of("core/src/main/resources/dataset/trains/eu/stops.txt")
                    .toAbsolutePath()
                    .normalize();

    private static final Path DEFAULT_OUTPUT =
            Path.of("core/src/main/resources/mail/eu-train-stations.rules")
                    .toAbsolutePath()
                    .normalize();

    static void main() {
        new EUTrainStationRulesCreator().generateDefaultRules();
    }

    @Override
    protected Path defaultInputPath() {
        return DEFAULT_INPUT;
    }

    @Override
    protected Path defaultOutputPath() {
        return DEFAULT_OUTPUT;
    }

    @Override
    protected String outputFileName() {
        return "eu-train-stations.rules";
    }

    @Override
    protected String stopCodeColumn() {
        return "stop_id";
    }

}