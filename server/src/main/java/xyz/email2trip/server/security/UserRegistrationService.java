package xyz.email2trip.server.security;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import xyz.email2trip.api.Interest;

import java.util.EnumSet;
import java.util.Locale;
import java.util.Set;

@Service
public class UserRegistrationService {

    private static final Set<Interest> DEFAULT_INTERESTS = EnumSet.of(
            Interest.CULTURE_HISTORIC,
            Interest.NATURE
    );

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public UserRegistrationService(UserRepository userRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional
    public void register(String rawEmail, String rawPassword) {
        String normalizedEmail = normalizeEmail(rawEmail);
        if (userRepository.existsByEmail(normalizedEmail)) {
            throw new DuplicateEmailException(normalizedEmail);
        }

        User account = new User(normalizedEmail, passwordEncoder.encode(rawPassword));
        account.replaceInterests(DEFAULT_INTERESTS);
        try {
            userRepository.saveAndFlush(account);
        } catch (DataIntegrityViolationException exception) {
            throw new DuplicateEmailException(normalizedEmail);
        }
    }

    public static String normalizeEmail(String rawEmail) {
        if (rawEmail == null) {
            throw new IllegalArgumentException("Email is required.");
        }

        return rawEmail.trim().toLowerCase(Locale.ROOT);
    }

}
