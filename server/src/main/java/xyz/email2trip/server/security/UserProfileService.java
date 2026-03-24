package xyz.email2trip.server.security;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import xyz.email2trip.api.Interest;

import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.Set;

@Service
public class UserProfileService {

    private static final int MAX_INTERESTS = 2;

    private final UserRepository userRepository;

    public UserProfileService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @Transactional(readOnly = true)
    public User getRequiredUser(String email) {
        String normalizedEmail = UserRegistrationService.normalizeEmail(email);
        return userRepository.findByEmail(normalizedEmail)
                .orElseThrow(() -> new IllegalArgumentException("User not found."));
    }

    @Transactional(readOnly = true)
    public Set<Interest> findInterests(String email) {
        return getRequiredUser(email).getInterests();
    }

    @Transactional
    public void updateInterests(String email, Collection<Interest> interests) {
        Set<Interest> uniqueInterests = interests == null
                ? Set.of()
                : new LinkedHashSet<>(interests);

        if (uniqueInterests.size() > MAX_INTERESTS) {
            throw new IllegalArgumentException("Select up to 2 interests.");
        }

        User user = getRequiredUser(email);
        user.replaceInterests(uniqueInterests);
        userRepository.save(user);
    }

}
