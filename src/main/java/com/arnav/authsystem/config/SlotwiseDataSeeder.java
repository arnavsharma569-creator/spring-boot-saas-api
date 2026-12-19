package com.arnav.authsystem.config;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;

import com.arnav.authsystem.entities.UserInfo;
import com.arnav.authsystem.entities.UserRole;
import com.arnav.authsystem.entities.ProviderStatus;
import com.arnav.authsystem.repository.RoleRepository;
import com.arnav.authsystem.repository.UserRepository;

@Configuration
public class SlotwiseDataSeeder {

    @Bean
    CommandLineRunner seedSlotwiseData(
            RoleRepository roleRepository,
            UserRepository userRepository,
            PasswordEncoder passwordEncoder,
            @Value("${slotwise.seed.enabled:false}") boolean seedAdmin,
            @Value("${slotwise.seed.admin-email:admin@slotwise.com}") String adminEmail,
            @Value("${SLOTWISE_SEED_ADMIN_PASSWORD:}") String adminPassword) {

        return args -> {
            for (String roleName : new String[] {"ROLE_CUSTOMER", "ROLE_PROVIDER", "ROLE_ADMIN"}) {
                if (roleRepository.findByName(roleName).isEmpty()) {
                    roleRepository.save(new UserRole(null, roleName));
                }
            }

            if (seedAdmin && (adminPassword == null || adminPassword.isBlank())) {
                throw new IllegalStateException("Set SLOTWISE_SEED_ADMIN_PASSWORD before enabling admin seed data");
            }

            if (seedAdmin && userRepository.findByUsername(adminEmail).isEmpty()) {
                UserRole adminRole = roleRepository.findByName("ROLE_ADMIN")
                        .orElseThrow(() -> new IllegalStateException("ROLE_ADMIN was not created"));
                Set<UserRole> roles = new HashSet<>();
                roles.add(adminRole);

                UserInfo admin = new UserInfo();
                admin.setUserId(UUID.randomUUID().toString());
                admin.setUsername(adminEmail);
                admin.setEmail(adminEmail);
                admin.setPassword(passwordEncoder.encode(adminPassword));
                admin.setRoles(roles);
                admin.setProviderStatus(ProviderStatus.NOT_APPLICABLE);
                userRepository.save(admin);
            }
        };
    }
}
