package com.arnav.authsystem.repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import com.arnav.authsystem.entities.AppointmentSlot;
import com.arnav.authsystem.entities.SlotStatus;

public interface AppointmentSlotRepository extends JpaRepository<AppointmentSlot, Long> {
    boolean existsByService_IdAndStartTime(Long serviceId, LocalDateTime startTime);
    List<AppointmentSlot> findByService_IdAndStatusAndStartTimeGreaterThanEqualAndEndTimeLessThanEqual(
            Long serviceId, SlotStatus status, LocalDateTime start, LocalDateTime end);
    Optional<AppointmentSlot> findByIdAndStatus(Long id, SlotStatus status);
}
