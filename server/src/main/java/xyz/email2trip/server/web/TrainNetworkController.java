package xyz.email2trip.server.web;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;
import xyz.email2trip.enricher.model.TrainNetworkShape;
import xyz.email2trip.enricher.repository.TrainNetworkShapeRepository;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/train-networks")
public class TrainNetworkController {

    private final Map<String, TrainNetworkShapeRepository> repositoriesByCountryCode;

    public TrainNetworkController(List<TrainNetworkShapeRepository> repositories) {
        this.repositoriesByCountryCode = repositories.stream()
                .collect(Collectors.toMap(TrainNetworkShapeRepository::countryCode, Function.identity()));
    }

    @GetMapping(path = "/{countryCode}/shapes", produces = MediaType.APPLICATION_JSON_VALUE)
    public List<TrainNetworkShape> shapes(@PathVariable String countryCode) {
        TrainNetworkShapeRepository repository = repositoriesByCountryCode.get(countryCode.toLowerCase(Locale.ROOT));
        if (repository == null) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Train network shapes are not available for country: " + countryCode);
        }
        return repository.findShapes();
    }
}
