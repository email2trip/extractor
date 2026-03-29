package xyz.email2trip.server.web;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import xyz.email2trip.api.Interest;
import xyz.email2trip.server.security.UserProfileService;

import java.security.Principal;
import java.util.List;

@Controller
public class ProfileController {

    private final UserProfileService userProfileService;

    public ProfileController(UserProfileService userProfileService) {
        this.userProfileService = userProfileService;
    }

    @PostMapping("/profile/interests")
    public String updateInterests(
            @RequestParam(name = "interests", required = false) List<Interest> interests,
            @RequestParam(name = "returnTo", defaultValue = "/trips") String returnTo,
            Principal principal,
            RedirectAttributes redirectAttributes
    ) {
        try {
            userProfileService.updateInterests(principal.getName(), interests);
            redirectAttributes.addFlashAttribute("profileSaved", "Interests updated.");
        } catch (IllegalArgumentException exception) {
            redirectAttributes.addFlashAttribute("profileError", exception.getMessage());
        }

        String redirectTarget = returnTo.startsWith("/trips") ? returnTo : "/trips";
        return "redirect:" + redirectTarget;
    }

}
