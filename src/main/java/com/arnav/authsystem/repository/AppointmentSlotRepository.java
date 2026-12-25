package com.arnav.authsystem.repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import com.arnav.authsystem.entities.AppointmentSlot;
import com.arnav.authsystem.entities.SlotStatus;

public interface AppointmentSlotRepository extends JpaRepository<AppointmentSlot, Long> {
    Optional<AppointmentSlot> findByService_IdAndStartTime(Long serviceId, LocalDateTime startTime);
    boolean existsByService_IdAndStartTime(Long serviceId, LocalDateTime startTime);
    List<AppointmentSlot> findByService_Provider_UserIdAndStartTimeGreaterThan(String providerId, LocalDateTime after);

    @Query("select s.service.provider.userId from AppointmentSlot s where s.id = :id")
    Optional<String> findProviderId(@Param("id") Long id);
    List<AppointmentSlot> findByService_IdAndStartTimeGreaterThanEqualAndStartTimeLessThan(
            Long serviceId, LocalDateTime start, LocalDateTime end);

    List<AppointmentSlot> findByService_IdAndStatusAndStartTimeGreaterThanEqualAndEndTimeLessThanEqual(
            Long serviceId, SlotStatus status, LocalDateTime start, LocalDateTime end);
    Optional<AppointmentSlot> findByIdAndStatus(Long id, SlotStatus status);
}
