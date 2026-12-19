package com.arnav.authsystem.dto;

import java.math.BigDecimal;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

import jakarta.validation.constraints.*;

public final class ApiDtos {
    private ApiDtos() {}

    public record ProviderApplicationRequest(
            @NotBlank @Size(max = 120) String businessName,
            @Size(max = 1000) String description) {}

    public record ServiceRequest(
            @NotBlank @Size(max = 120) String name,
            @Size(max = 1000) String description,
            @NotNull @DecimalMin("0.00") BigDecimal price,
            @NotNull @Min(5) @Max(480) Integer durationMinutes) {}

    public record AvailabilityRequest(
            @NotNull DayOfWeek dayOfWeek,
            @NotNull LocalTime startTime,
            @NotNull LocalTime endTime) {}

    public record SlotGenerationRequest(
            @NotNull LocalDate dateFrom,
            @NotNull LocalDate dateTo) {}

    public record BookingRequest(@NotNull Long slotId) {}

    public record ServiceResponse(
            Long id, String providerId, String providerUsername, String name,
            String description, BigDecimal price, Integer durationMinutes, boolean active) {}

    public record AvailabilityResponse(
            Long id, String providerId, DayOfWeek dayOfWeek,
            LocalTime startTime, LocalTime endTime) {}

    public record SlotResponse(
            Long id, Long serviceId, String serviceName,
            LocalDateTime startTime, LocalDateTime endTime, String status) {}

    public record BookingResponse(
            Long id, Long slotId, Long serviceId, String serviceName,
            String providerUsername, String customerUsername,
            LocalDateTime startTime, LocalDateTime endTime,
            BigDecimal totalPrice, String status) {}
}
