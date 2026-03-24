package xyz.email2trip.server.web;

import java.security.Principal;
import java.util.List;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import xyz.email2trip.api.Interest;
import xyz.email2trip.server.security.User;
import xyz.email2trip.server.security.UserProfileService;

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

    private final UserProfileService userProfileService;

    public PageController(UserProfileService userProfileService) {
        this.userProfileService = userProfileService;
    }

    @GetMapping({"/", "/login"})
    public String homePage() {
        return "login";
    }

    @GetMapping("/app")
    public String appPage(Model model, Principal principal) {
        User user = userProfileService.getRequiredUser(principal.getName());
        model.addAttribute("userEmail", user.getEmail());
        model.addAttribute("selectedInterests", user.getInterests());
        model.addAttribute("interestOptions", INTEREST_OPTIONS);
        return "app";
    }

    @GetMapping("/register")
    public String registerPage() {
        return "register";
    }

}
