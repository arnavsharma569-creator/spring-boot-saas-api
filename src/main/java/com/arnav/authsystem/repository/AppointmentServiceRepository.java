package com.arnav.authsystem.repository;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import com.arnav.authsystem.entities.AppointmentService;

public interface AppointmentServiceRepository extends JpaRepository<AppointmentService, Long> {
    List<AppointmentService> findByActiveTrue();
    List<AppointmentService> findByProvider_UserId(String providerId);
    List<AppointmentService> findByProvider_UserIdAndActiveTrue(String providerId);
}
