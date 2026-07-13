package com.aetherai.config;

import com.aetherai.user.Role;
import com.aetherai.user.User;
import com.aetherai.user.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.util.Set;

/** Seeds demo principals for local development. Rotate/remove before production. */
@Configuration
public class DataSeeder {

    private static final Logger log = LoggerFactory.getLogger(DataSeeder.class);

    @Bean
    CommandLineRunner seedUsers(UserRepository users, PasswordEncoder encoder) {
        return args -> {
            if (users.existsByUsername("admin")) return;
            users.save(new User("admin", encoder.encode("ChangeMe123!"),
                    Set.of(Role.ROLE_ADMIN, Role.ROLE_ANALYST, Role.ROLE_USER)));
            users.save(new User("analyst", encoder.encode("ChangeMe123!"),
                    Set.of(Role.ROLE_ANALYST, Role.ROLE_USER)));
            log.warn("Seeded default users admin/analyst with password 'ChangeMe123!' -- change immediately.");
        };
    }
}
