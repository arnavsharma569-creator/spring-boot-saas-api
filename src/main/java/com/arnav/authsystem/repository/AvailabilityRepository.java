package com.arnav.authsystem.repository;

import java.time.DayOfWeek;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import com.arnav.authsystem.entities.Availability;

public interface AvailabilityRepository extends JpaRepository<Availability, Long> {
    List<Availability> findByProvider_UserId(String providerId);
    List<Availability> findByProvider_UserIdAndDayOfWeek(String providerId, DayOfWeek dayOfWeek);
}
