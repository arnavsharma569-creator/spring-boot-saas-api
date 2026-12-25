package com.arnav.authsystem.repository;

import java.util.List;
import java.util.Optional;
import java.time.LocalDateTime;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.data.jpa.repository.JpaRepository;
import com.arnav.authsystem.entities.Booking;
import com.arnav.authsystem.entities.BookingStatus;

public interface BookingRepository extends JpaRepository<Booking, Long> {
    List<Booking> findByCustomer_UserIdOrderByCreatedAtDesc(String customerId);
    List<Booking> findBySlot_Service_Provider_UserIdOrderByCreatedAtDesc(String providerId);
    boolean existsBySlot_IdAndStatus(Long slotId, BookingStatus status);
    boolean existsBySlot_Id(Long slotId);

    @Query("select b.slot.service.provider.userId from Booking b where b.id = :id")
    Optional<String> findProviderId(@Param("id") Long id);

    @Query("select b.customer.userId from Booking b where b.id = :id")
    Optional<String> findCustomerId(@Param("id") Long id);

    @Query("select count(b) from Booking b where b.customer.userId = :customerId " +
           "and b.status = :status and b.slot.startTime < :end and b.slot.endTime > :start")
    long countCustomerOverlappingBookings(@Param("customerId") String customerId,
            @Param("status") BookingStatus status,
            @Param("start") LocalDateTime start,
            @Param("end") LocalDateTime end);

    @Query("select count(b) from Booking b where b.slot.service.provider.userId = :providerId " +
           "and b.status = :status and b.slot.startTime < :end and b.slot.endTime > :start")
    long countProviderOverlappingBookings(@Param("providerId") String providerId,
            @Param("status") BookingStatus status,
            @Param("start") LocalDateTime start,
            @Param("end") LocalDateTime end);
}
