
package com.attendence.config;

import com.attendence.entity.AppUser;
import com.attendence.repository.AppUserRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;

@Configuration
public class AdminInitializer {

    @Value("${app.admin.email}")
    private String adminEmail;

    @Value("${app.admin.password}")
    private String adminPassword;

    @Bean
    public CommandLineRunner createInitialAdmin(
            AppUserRepository appUserRepository,
            PasswordEncoder passwordEncoder) {

        return args -> {

            if (appUserRepository.existsByEmailIgnoreCase(adminEmail)) {
                System.out.println("Initial Admin account already exists.");
                return;
            }

            AppUser admin = new AppUser();

            admin.setFullName("System Administrator");
            admin.setEmail(adminEmail.trim());
            admin.setPasswordHash(
                    passwordEncoder.encode(adminPassword)
            );
            admin.setRole("ADMIN");
            admin.setEnabled(true);
            admin.setWorker(null);

            appUserRepository.save(admin);

            System.out.println("Initial Admin account created successfully.");
        };
    }
}
