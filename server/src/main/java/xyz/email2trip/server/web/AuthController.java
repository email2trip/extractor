package xyz.email2trip.server.web;

import jakarta.validation.Valid;
import org.springframework.http.MediaType;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;
import xyz.email2trip.server.config.AuthProperties;
import xyz.email2trip.server.security.UserRegistrationService;

import java.net.URI;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthProperties authProperties;
    private final UserRegistrationService userRegistrationService;

    public AuthController(AuthProperties authProperties, UserRegistrationService userRegistrationService) {
        this.authProperties = authProperties;
        this.userRegistrationService = userRegistrationService;
    }

    @PostMapping(path = "/register", consumes = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<Void> register(@Valid @RequestBody RegisterRequest request) {
        // Por el momento desactivamos el registro de nuevos usuarios cuando se hace el deploy en la nube
        if (!authProperties.registrationEnabled()) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Registration is disabled.");
        }
        userRegistrationService.register(request.email(), request.password());
        return ResponseEntity.created(URI.create("/login")).build();
    }

}
