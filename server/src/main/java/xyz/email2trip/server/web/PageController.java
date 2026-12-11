package xyz.email2trip.server.web;

import java.security.Principal;
import java.util.List;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.server.ResponseStatusException;
import xyz.email2trip.api.Interest;
import xyz.email2trip.api.TripSummaryResponse;
import xyz.email2trip.server.config.AuthProperties;
import xyz.email2trip.server.security.User;
import xyz.email2trip.server.security.UserProfileService;
import xyz.email2trip.server.service.TripApplicationService;

import static org.springframework.http.HttpStatus.NOT_FOUND;

@Controller
public class PageController {

    private static final List<InterestOption> INTEREST_OPTIONS = List.of(
            new InterestOption(
                    Interest.CULTURE_HISTORIC,
                    Interest.CULTURE_HISTORIC.label(),
                    "🏛️",
                    "badge bg-primary-subtle text-primary-emphasis border border-primary-subtle d-inline-flex align-items-center gap-2"
                    ,
                    "form-check border border-primary-subtle rounded-3 p-3 h-100 d-flex align-items-center gap-3 bg-primary-subtle text-primary-emphasis"
            ),
            new InterestOption(
                    Interest.NATURE,
                    Interest.NATURE.label(),
                    "🌿",
                    "badge bg-success-subtle text-success-emphasis border border-success-subtle d-inline-flex align-items-center gap-2"
                    ,
                    "form-check border border-success-subtle rounded-3 p-3 h-100 d-flex align-items-center gap-3 bg-success-subtle text-success-emphasis"
            ),
            new InterestOption(
                    Interest.SHOPPING,
                    Interest.SHOPPING.label(),
                    "🛍️",
                    "badge bg-warning-subtle text-warning-emphasis border border-warning-subtle d-inline-flex align-items-center gap-2"
                    ,
                    "form-check border border-warning-subtle rounded-3 p-3 h-100 d-flex align-items-center gap-3 bg-warning-subtle text-warning-emphasis"
            ),
            new InterestOption(
                    Interest.NIGHTLIFE,
                    Interest.NIGHTLIFE.label(),
                    "🌙",
                    "badge d-inline-flex align-items-center gap-2",
                    "form-check border rounded-3 p-3 h-100 d-flex align-items-center gap-3"
            ),
            new InterestOption(
                    Interest.RELIGIOUS,
                    Interest.RELIGIOUS.label(),
                    "⛪",
                    "badge d-inline-flex align-items-center gap-2",
                    "form-check border rounded-3 p-3 h-100 d-flex align-items-center gap-3"
            )
    );

    private final AuthProperties authProperties;
    private final UserProfileService userProfileService;
    private final TripApplicationService tripApplicationService;
    private final String cartoApiKey;

    public PageController(
            AuthProperties authProperties,
            UserProfileService userProfileService,
            TripApplicationService tripApplicationService,
            @Value("${CARTO_BASEMAPS_API_KEY:${Your_API_key:}}") String cartoApiKey
    ) {
        this.authProperties = authProperties;
        this.userProfileService = userProfileService;
        this.tripApplicationService = tripApplicationService;
        this.cartoApiKey = cartoApiKey;
    }

    @GetMapping({"/", "/login"})
    public String homePage(Model model) {
        model.addAttribute("registrationEnabled", authProperties.registrationEnabled());
        return "login";
    }

    @GetMapping("/app")
    public String appPage() {
        return "redirect:/trips";
    }

    @GetMapping("/trips")
    public String tripsPage(Model model, Principal principal) {
        User user = userProfileService.getRequiredUser(principal.getName());
        model.addAttribute("userEmail", user.getEmail());
        model.addAttribute("selectedInterests", user.getInterests());
        model.addAttribute("interestOptions", INTEREST_OPTIONS);
        model.addAttribute("trips", tripApplicationService.listTrips(user.getEmail()));
        return "trips";
    }

    @GetMapping("/trips/new")
    public String newTripPage(Model model, Principal principal) {
        User user = userProfileService.getRequiredUser(principal.getName());
        model.addAttribute("userEmail", user.getEmail());
        return "trip-new";
    }

    @GetMapping("/trips/{tripId}")
    public String tripDetailPage(@PathVariable Long tripId, Model model, Principal principal) {
        User user = userProfileService.getRequiredUser(principal.getName());
        TripSummaryResponse trip = tripApplicationService.findTripSummary(user.getEmail(), tripId)
                .orElseThrow(() -> new ResponseStatusException(NOT_FOUND, "Trip not found."));

        model.addAttribute("userEmail", user.getEmail());
        model.addAttribute("trip", trip);
        model.addAttribute("tripId", tripId);
        model.addAttribute("cartoApiKey", cartoApiKey);
        model.addAttribute("selectedInterests", user.getInterests());
        model.addAttribute("interestOptions", INTEREST_OPTIONS);
        return "app";
    }

    @GetMapping("/register")
    public String registerPage() {
        if (!authProperties.registrationEnabled()) {
            throw new ResponseStatusException(NOT_FOUND, "Registration is disabled.");
        }
        return "register";
    }

}
