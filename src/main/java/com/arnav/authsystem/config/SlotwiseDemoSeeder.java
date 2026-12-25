
package com.arnav.authsystem.config;

import java.math.BigDecimal;
import java.time.*;
import java.util.*;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import com.arnav.authsystem.entities.*;
import com.arnav.authsystem.repository.*;

@Configuration
public class SlotwiseDemoSeeder {

    @Bean
    CommandLineRunner seedSlotwiseDemo(
            UserRepository users,
            RoleRepository roles,
            AppointmentServiceRepository services,
            AvailabilityRepository availability,
            AppointmentSlotRepository slots,
            BookingRepository bookings,
            PasswordEncoder encoder,
            PlatformTransactionManager transactionManager,
            @Value("${slotwise.seed.demo:false}") boolean enabled,
            @Value("${SLOTWISE_DEMO_PASSWORD:}") String demoPassword) {

        return args -> {
            if (!enabled) {
                return;
            }

            if (demoPassword == null || demoPassword.isBlank()) {
                throw new IllegalStateException(
                        "Set SLOTWISE_DEMO_PASSWORD before enabling demo seeding."
                );
            }

            new TransactionTemplate(transactionManager).executeWithoutResult(status ->
                    seed(users, roles, services, availability,
                            slots, bookings, encoder, demoPassword)
            );
        };
    }

    private void seed(
            UserRepository users,
            RoleRepository roles,
            AppointmentServiceRepository services,
            AvailabilityRepository availability,
            AppointmentSlotRepository slots,
            BookingRepository bookings,
            PasswordEncoder encoder,
            String password) {

        UserRole customerRole = roles.findByName("ROLE_CUSTOMER")
                .orElseGet(() -> roles.save(new UserRole(null, "ROLE_CUSTOMER")));

        UserRole providerRole = roles.findByName("ROLE_PROVIDER")
                .orElseGet(() -> roles.save(new UserRole(null, "ROLE_PROVIDER")));

        String[][] people = {
                {"Olivia Chen", "olivia.chen@slotwise.demo", "PROVIDER"},
                {"Liam Patel", "liam.patel@slotwise.demo", "PROVIDER"},
                {"Sophia Williams", "sophia.williams@slotwise.demo", "PROVIDER"},
                {"Ethan Brooks", "ethan.brooks@slotwise.demo", "CUSTOMER"},
                {"Ava Thompson", "ava.thompson@slotwise.demo", "CUSTOMER"},
                {"Noah Wilson", "noah.wilson@slotwise.demo", "CUSTOMER"},
                {"Mia Anderson", "mia.anderson@slotwise.demo", "CUSTOMER"},
                {"Jack Taylor", "jack.taylor@slotwise.demo", "CUSTOMER"}
        };

        Map<String, UserInfo> peopleByName = new LinkedHashMap<>();

        for (String[] row : people) {
            boolean isProvider = row[2].equals("PROVIDER");

            UserInfo user = users.findByUsername(row[0]).orElseGet(() -> {
                UserInfo created = new UserInfo();
                created.setUserId(UUID.randomUUID().toString());
                created.setUsername(row[0]);
                created.setEmail(row[1]);
                created.setPassword(encoder.encode(password));
                created.setRoles(new HashSet<>(Set.of(
                        isProvider ? providerRole : customerRole
                )));
                created.setProviderStatus(
                        isProvider
                                ? ProviderStatus.APPROVED
                                : ProviderStatus.NOT_APPLICABLE
                );

                return users.save(created);
            });

            if (!user.getRoles().stream().anyMatch(role ->
                    role.getName().equals(
                            isProvider ? "ROLE_PROVIDER" : "ROLE_CUSTOMER"
                    ))) {
                user.getRoles().add(
                        isProvider ? providerRole : customerRole
                );
            }

            if (isProvider) {
                user.setProviderStatus(ProviderStatus.APPROVED);
            }

            users.save(user);
            peopleByName.put(row[0], user);
        }

        String[][] serviceNames = {
                {"Haircut", "Beard Trim", "Hair Styling"},
                {"Personal Training", "Fitness Assessment", "Yoga Session"},
                {"Consultation", "Skin Treatment", "Wellness Session"}
        };

        String[][] descriptions = {
                {
                        "A tailored haircut appointment.",
                        "Professional beard shaping and trim.",
                        "Styling for your next occasion."
                },
                {
                        "One-to-one personal training.",
                        "A personalised fitness assessment.",
                        "A guided one-to-one yoga session."
                },
                {
                        "A one-to-one professional consultation.",
                        "A personalised skin treatment.",
                        "A relaxing wellness session."
                }
        };

        String[] providerNames = {
                "Olivia Chen",
                "Liam Patel",
                "Sophia Williams"
        };

        String[] prices = {"45.00", "25.00", "60.00"};

        for (int i = 0; i < providerNames.length; i++) {

            UserInfo provider = peopleByName.get(providerNames[i]);

            List<AppointmentService> providerServices =
                    services.findByProvider_UserId(provider.getUserId());

            if (providerServices.isEmpty()) {
                providerServices = new ArrayList<>();

                for (int j = 0; j < 3; j++) {
                    AppointmentService service = new AppointmentService();

                    service.setProvider(provider);
                    service.setName(serviceNames[i][j]);
                    service.setDescription(descriptions[i][j]);
                    service.setPrice(new BigDecimal(prices[j]));
                    service.setDurationMinutes(j == 1 ? 30 : 60);
                    service.setActive(true);

                    providerServices.add(services.save(service));
                }
            }

            if (availability.findByProvider_UserId(
                    provider.getUserId()).isEmpty()) {

                for (DayOfWeek day : List.of(
                        DayOfWeek.MONDAY,
                        DayOfWeek.TUESDAY,
                        DayOfWeek.WEDNESDAY,
                        DayOfWeek.THURSDAY,
                        DayOfWeek.FRIDAY)) {

                    Availability window = new Availability();

                    window.setProvider(provider);
                    window.setDayOfWeek(day);
                    window.setStartTime(LocalTime.of(9, 0));
                    window.setEndTime(LocalTime.of(17, 0));

                    availability.save(window);
                }
            }

            for (AppointmentService service : providerServices) {

                for (int offset = 1; offset <= 21; offset++) {

                    LocalDate date = LocalDate.now().plusDays(offset);

                    if (date.getDayOfWeek().getValue() > 5) {
                        continue;
                    }

                    List<Availability> windows =
                            availability.findByProvider_UserIdAndDayOfWeek(
                                    provider.getUserId(),
                                    date.getDayOfWeek()
                            );

                    for (Availability window : windows) {

                        LocalDateTime cursor =
                                LocalDateTime.of(date, window.getStartTime());

                        LocalDateTime finish =
                                LocalDateTime.of(date, window.getEndTime());

                        while (!cursor.plusMinutes(
                                service.getDurationMinutes()).isAfter(finish)) {

                            if (!slots.existsByService_IdAndStartTime(
                                    service.getId(), cursor)) {

                                AppointmentSlot slot = new AppointmentSlot();

                                slot.setService(service);
                                slot.setStartTime(cursor);
                                slot.setEndTime(
                                        cursor.plusMinutes(
                                                service.getDurationMinutes()
                                        )
                                );
                                slot.setStatus(SlotStatus.AVAILABLE);

                                slots.save(slot);
                            }

                            cursor = cursor.plusMinutes(
                                    service.getDurationMinutes()
                            );
                        }
                    }
                }
            }
        }

        // Create three example bookings only when no bookings exist.
        if (bookings.count() == 0) {

            List<AppointmentSlot> availableSlots = slots.findAll().stream()
                    .filter(slot ->
                            slot.getStatus() == SlotStatus.AVAILABLE)
                    .filter(slot ->
                            slot.getStartTime().isAfter(
                                    LocalDateTime.now().plusDays(1)))
                    .sorted(Comparator.comparing(
                            AppointmentSlot::getStartTime))
                    .toList();

            String[] customerNames = {
                    "Ethan Brooks",
                    "Ava Thompson",
                    "Noah Wilson"
            };

            int bookingCount = Math.min(
                    customerNames.length,
                    availableSlots.size()
            );

            for (int i = 0; i < bookingCount; i++) {

                AppointmentSlot slot = availableSlots.get(i);

                Booking booking = new Booking();

                booking.setCustomer(
                        peopleByName.get(customerNames[i])
                );
                booking.setSlot(slot);
                booking.setTotalPrice(slot.getService().getPrice());
                booking.setStatus(BookingStatus.CONFIRMED);

                slot.setStatus(SlotStatus.BOOKED);

                slots.save(slot);
                bookings.save(booking);
            }
        }
    }
}
