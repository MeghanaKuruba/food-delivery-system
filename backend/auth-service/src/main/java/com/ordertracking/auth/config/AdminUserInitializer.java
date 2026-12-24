package com.ordertracking.auth.config;

import com.ordertracking.auth.entity.Role;
import com.ordertracking.auth.entity.User;
import com.ordertracking.auth.repository.UserRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

import java.util.regex.Pattern;

/**
 * Creates the platform ADMIN user (KYC reviewer) on startup.
 *
 * There is no public endpoint that can create an ADMIN. The credentials come from
 * config (admin.bootstrap.*), set in the git-ignored application-local.yaml or as
 * environment variables (ADMIN_EMAIL / ADMIN_PASSWORD). Nothing is created when
 * they are missing, and an existing user with the same email is left untouched.
 */
@Component
@Slf4j
public class AdminUserInitializer implements ApplicationRunner {

    private static final Pattern STRONG_PASSWORD =
            Pattern.compile("^(?=.*[a-z])(?=.*[A-Z])(?=.*\\d)(?=.*[@$!%*?&]).{8,}$");

    private final UserRepository userRepository;

    private final PasswordEncoder passwordEncoder;

    private final String name;

    private final String email;

    private final String password;

    private final String phoneNumber;

    public AdminUserInitializer(
            UserRepository userRepository,
            PasswordEncoder passwordEncoder,
            @Value("${admin.bootstrap.name:Platform Admin}") String name,
            @Value("${admin.bootstrap.email:}") String email,
            @Value("${admin.bootstrap.password:}") String password,
            @Value("${admin.bootstrap.phone-number:9000000000}") String phoneNumber
    ) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.name = name;
        this.email = email;
        this.password = password;
        this.phoneNumber = phoneNumber;
    }

    @Override
    public void run(ApplicationArguments args) {

        if (email.isBlank() || password.isBlank()) {
            log.warn("Admin bootstrap skipped: admin.bootstrap.email / admin.bootstrap.password are not configured.");
            return;
        }

        String normalizedEmail = email.trim();

        if (userRepository.existsByEmail(normalizedEmail)) {
            log.info("Admin bootstrap skipped: user already exists. email={}", normalizedEmail);
            return;
        }

        if (!STRONG_PASSWORD.matcher(password).matches()) {
            log.error("Admin bootstrap skipped: admin.bootstrap.password must have at least 8 characters "
                    + "with upper and lower case letters, a digit and a special character.");
            return;
        }

        userRepository.save(User.builder()
                .name(name)
                .email(normalizedEmail)
                .password(passwordEncoder.encode(password))
                .phoneNumber(phoneNumber)
                .role(Role.ADMIN)
                .build());

        log.info("Admin user created from configuration. email={}", normalizedEmail);
    }
}
