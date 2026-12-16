package com.fixora.fixora.config;

import com.fixora.fixora.entity.User;
import com.fixora.fixora.enums.UserRole;
import com.fixora.fixora.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;

@Component
public class AdminBootstrapRunner implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(AdminBootstrapRunner.class);

    private final AppProperties appProperties;
    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public AdminBootstrapRunner(
            AppProperties appProperties,
            UserRepository userRepository,
            PasswordEncoder passwordEncoder
    ) {
        this.appProperties = appProperties;
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        String name = appProperties.getAdmin().getName();
        String email = appProperties.getAdmin().getEmail();
        String password = appProperties.getAdmin().getPassword();

        if (isBlank(name) || isBlank(email) || isBlank(password)) {
            log.info("Admin bootstrap skipped: FIXORA_ADMIN_NAME, FIXORA_ADMIN_EMAIL, or FIXORA_ADMIN_PASSWORD not configured.");
            return;
        }

        String normalizedEmail = email.trim().toLowerCase(Locale.ROOT);
        if (userRepository.existsByEmailIgnoreCase(normalizedEmail)) {
            log.debug("Admin bootstrap skipped: user with configured admin email already exists.");
            return;
        }

        User admin = new User();
        admin.setFullName(name.trim());
        admin.setEmail(normalizedEmail);
        admin.setPasswordHash(passwordEncoder.encode(password));
        admin.setRole(UserRole.ADMIN);
        admin.setActive(true);
        admin.setMustChangePassword(false);

        userRepository.save(admin);
        log.info("Initial administrator account created for email: {}", normalizedEmail);
    }

    private boolean isBlank(String val) {
        return val == null || val.trim().isEmpty();
    }
}
