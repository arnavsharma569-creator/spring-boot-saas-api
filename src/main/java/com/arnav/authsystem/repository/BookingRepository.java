package com.arnav.authsystem.repository;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import com.arnav.authsystem.entities.Booking;
import com.arnav.authsystem.entities.BookingStatus;

public interface BookingRepository extends JpaRepository<Booking, Long> {
    List<Booking> findByCustomer_UserIdOrderByCreatedAtDesc(String customerId);
    List<Booking> findBySlot_Service_Provider_UserIdOrderByCreatedAtDesc(String providerId);
    boolean existsBySlot_IdAndStatus(Long slotId, BookingStatus status);
}
