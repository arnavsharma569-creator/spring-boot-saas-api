package com.arnav.authsystem.service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.arnav.authsystem.dto.ApiDtos.*;
import com.arnav.authsystem.entities.*;
import com.arnav.authsystem.repository.*;

import lombok.RequiredArgsConstructor;

@Service
@RequiredArgsConstructor
public class SlotwiseBackendService {
    private final UserRepository users;
    private final RoleRepository roles;
    private final AppointmentServiceRepository services;
    private final AvailabilityRepository availability;
    private final AppointmentSlotRepository slots;
    private final BookingRepository bookings;
    private final CurrentUserService currentUser;

    private UserRole role(String name) {
        return roles.findByName(name).orElseThrow(
                () -> new IllegalStateException("Missing role " + name + "; restart the app so role seeding can run"));
    }

    private boolean hasRole(UserInfo user, String roleName) {
        return user.getRoles().stream().anyMatch(r -> roleName.equalsIgnoreCase(r.getName()));
    }

    private void requireRole(UserInfo user, String roleName) {
        if (!hasRole(user, roleName)) throw new AccessDeniedException("This action requires " + roleName);
    }

    private void requireApprovedProvider(UserInfo user) {
        requireRole(user, "ROLE_PROVIDER");
        if (user.getProviderStatus() != ProviderStatus.APPROVED) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Provider approval is required");
        }
    }

    private AppointmentService ownedService(Long id, UserInfo provider) {
        AppointmentService service = services.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Service not found"));
        if (!service.getProvider().getUserId().equals(provider.getUserId())) {
            throw new AccessDeniedException("You can only manage your own services");
        }
        return service;
    }

    @Transactional
    public String applyAsProvider(ProviderApplicationRequest request) {
        UserInfo user = currentUser.requireUser();
        if (hasRole(user, "ROLE_ADMIN")) throw new ResponseStatusException(HttpStatus.CONFLICT, "Admin accounts cannot apply as providers");
        if (user.getProviderStatus() == ProviderStatus.PENDING || user.getProviderStatus() == ProviderStatus.APPROVED) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "A provider application already exists");
        }
        user.getRoles().add(role("ROLE_PROVIDER"));
        user.setProviderStatus(ProviderStatus.PENDING);
        users.save(user);
        return "Provider application submitted";
    }

    @Transactional
    public String reviewProvider(String userId, boolean approve) {
        UserInfo admin = currentUser.requireUser();
        requireRole(admin, "ROLE_ADMIN");
        UserInfo applicant = users.findById(userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found"));
        if (applicant.getProviderStatus() != ProviderStatus.PENDING) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "User does not have a pending provider application");
        }
        applicant.setProviderStatus(approve ? ProviderStatus.APPROVED : ProviderStatus.REJECTED);
        users.save(applicant);
        return approve ? "Provider approved" : "Provider rejected";
    }

    @Transactional(readOnly = true)
    public List<UserInfo> pendingProviders() {
        UserInfo admin = currentUser.requireUser();
        requireRole(admin, "ROLE_ADMIN");
        return users.findAll().stream()
                .filter(u -> u.getProviderStatus() == ProviderStatus.PENDING)
                .toList();
    }

    @Transactional
    public ServiceResponse createService(ServiceRequest request) {
        UserInfo provider = currentUser.requireUser();
        requireApprovedProvider(provider);
        AppointmentService entity = new AppointmentService();
        entity.setProvider(provider);
        applyService(entity, request);
        return serviceResponse(services.save(entity));
    }

    @Transactional
    public ServiceResponse updateService(Long id, ServiceRequest request) {
        UserInfo provider = currentUser.requireUser();
        requireApprovedProvider(provider);
        AppointmentService entity = ownedService(id, provider);
        applyService(entity, request);
        return serviceResponse(services.save(entity));
    }

    private void applyService(AppointmentService entity, ServiceRequest request) {
        entity.setName(request.name().trim());
        entity.setDescription(request.description());
        entity.setPrice(request.price());
        entity.setDurationMinutes(request.durationMinutes());
    }

    @Transactional
    public void deactivateService(Long id) {
        UserInfo provider = currentUser.requireUser();
        requireApprovedProvider(provider);
        AppointmentService entity = ownedService(id, provider);
        entity.setActive(false);
        services.save(entity);
    }

    @Transactional(readOnly = true)
    public List<ServiceResponse> listServices() {
        return services.findByActiveTrue().stream().map(this::serviceResponse).toList();
    }

    @Transactional(readOnly = true)
    public List<ServiceResponse> myServices() {
        UserInfo provider = currentUser.requireUser();
        requireApprovedProvider(provider);
        return services.findByProvider_UserId(provider.getUserId()).stream().map(this::serviceResponse).toList();
    }

    private ServiceResponse serviceResponse(AppointmentService s) {
        return new ServiceResponse(s.getId(), s.getProvider().getUserId(), s.getProvider().getUsername(),
                s.getName(), s.getDescription(), s.getPrice(), s.getDurationMinutes(), s.isActive());
    }

    @Transactional
    public AvailabilityResponse addAvailability(AvailabilityRequest request) {
        UserInfo provider = currentUser.requireUser();
        requireApprovedProvider(provider);
        validateTimeRange(request.startTime(), request.endTime());
        List<Availability> existing = availability.findByProvider_UserIdAndDayOfWeek(provider.getUserId(), request.dayOfWeek());
        boolean overlap = existing.stream().anyMatch(a ->
                request.startTime().isBefore(a.getEndTime()) && request.endTime().isAfter(a.getStartTime()));
        if (overlap) throw new ResponseStatusException(HttpStatus.CONFLICT, "Availability overlaps an existing period");
        Availability entity = new Availability();
        entity.setProvider(provider);
        entity.setDayOfWeek(request.dayOfWeek());
        entity.setStartTime(request.startTime());
        entity.setEndTime(request.endTime());
        return availabilityResponse(availability.save(entity));
    }

    @Transactional
    public AvailabilityResponse updateAvailability(Long id, AvailabilityRequest request) {
        UserInfo provider = currentUser.requireUser();
        requireApprovedProvider(provider);
        validateTimeRange(request.startTime(), request.endTime());
        Availability entity = availability.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Availability not found"));
        if (!entity.getProvider().getUserId().equals(provider.getUserId())) throw new AccessDeniedException("Not your availability");
        boolean overlap = availability.findByProvider_UserIdAndDayOfWeek(provider.getUserId(), request.dayOfWeek()).stream()
                .filter(a -> !a.getId().equals(id))
                .anyMatch(a -> request.startTime().isBefore(a.getEndTime()) && request.endTime().isAfter(a.getStartTime()));
        if (overlap) throw new ResponseStatusException(HttpStatus.CONFLICT, "Availability overlaps an existing period");
        entity.setDayOfWeek(request.dayOfWeek());
        entity.setStartTime(request.startTime());
        entity.setEndTime(request.endTime());
        return availabilityResponse(availability.save(entity));
    }

    @Transactional(readOnly = true)
    public List<AvailabilityResponse> myAvailability() {
        UserInfo provider = currentUser.requireUser();
        requireApprovedProvider(provider);
        return availability.findByProvider_UserId(provider.getUserId()).stream().map(this::availabilityResponse).toList();
    }

    private void validateTimeRange(LocalTime start, LocalTime end) {
        if (!end.isAfter(start)) throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "End time must be after start time");
    }

    private AvailabilityResponse availabilityResponse(Availability a) {
        return new AvailabilityResponse(a.getId(), a.getProvider().getUserId(), a.getDayOfWeek(), a.getStartTime(), a.getEndTime());
    }

    @Transactional
    public int generateSlots(Long serviceId, SlotGenerationRequest request) {
        UserInfo provider = currentUser.requireUser();
        requireApprovedProvider(provider);
        AppointmentService service = ownedService(serviceId, provider);
        if (!service.isActive()) throw new ResponseStatusException(HttpStatus.CONFLICT, "Service is inactive");
        if (request.dateTo().isBefore(request.dateFrom()) ||
                request.dateTo().isAfter(request.dateFrom().plusDays(90))) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Date range must be valid and no longer than 90 days");
        }
        int created = 0;
        for (LocalDate date = request.dateFrom(); !date.isAfter(request.dateTo()); date = date.plusDays(1)) {
            for (Availability window : availability.findByProvider_UserIdAndDayOfWeek(provider.getUserId(), date.getDayOfWeek())) {
                LocalDateTime cursor = LocalDateTime.of(date, window.getStartTime());
                LocalDateTime finish = LocalDateTime.of(date, window.getEndTime());
                while (!cursor.plusMinutes(service.getDurationMinutes()).isAfter(finish)) {
                    LocalDateTime end = cursor.plusMinutes(service.getDurationMinutes());
                    if (!slots.existsByService_IdAndStartTime(serviceId, cursor)) {
                        AppointmentSlot slot = new AppointmentSlot();
                        slot.setService(service);
                        slot.setStartTime(cursor);
                        slot.setEndTime(end);
                        slot.setStatus(SlotStatus.AVAILABLE);
                        slots.save(slot);
                        created++;
                    }
                    cursor = end;
                }
            }
        }
        return created;
    }

    @Transactional(readOnly = true)
    public List<SlotResponse> availableSlots(Long serviceId, LocalDate from, LocalDate to) {
        if (to.isBefore(from) || to.isAfter(from.plusDays(90))) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Date range must be valid and no longer than 90 days");
        }
        AppointmentService service = services.findById(serviceId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Service not found"));
        if (!service.isActive()) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Service not found");
        return slots.findByService_IdAndStatusAndStartTimeGreaterThanEqualAndEndTimeLessThanEqual(
                serviceId, SlotStatus.AVAILABLE, from.atStartOfDay(), to.plusDays(1).atStartOfDay())
                .stream().sorted(Comparator.comparing(AppointmentSlot::getStartTime)).map(this::slotResponse).toList();
    }

    private SlotResponse slotResponse(AppointmentSlot s) {
        return new SlotResponse(s.getId(), s.getService().getId(), s.getService().getName(),
                s.getStartTime(), s.getEndTime(), s.getStatus().name());
    }

    @Transactional
    public BookingResponse book(BookingRequest request) {
        UserInfo customer = currentUser.requireUser();
        requireRole(customer, "ROLE_CUSTOMER");
        AppointmentSlot slot = slots.findById(request.slotId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Slot not found"));
        if (slot.getStatus() != SlotStatus.AVAILABLE) throw new ResponseStatusException(HttpStatus.CONFLICT, "Slot is not available");
        if (!slot.getService().isActive()) throw new ResponseStatusException(HttpStatus.CONFLICT, "Service is inactive");
        if (slot.getStartTime().isBefore(LocalDateTime.now())) throw new ResponseStatusException(HttpStatus.CONFLICT, "Cannot book a slot in the past");
        if (bookings.existsBySlot_IdAndStatus(slot.getId(), BookingStatus.CONFIRMED)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Slot already has a confirmed booking");
        }
        Booking booking = new Booking();
        booking.setCustomer(customer);
        booking.setSlot(slot);
        booking.setTotalPrice(slot.getService().getPrice());
        booking.setStatus(BookingStatus.CONFIRMED);
        slot.setStatus(SlotStatus.BOOKED);
        slots.save(slot);
        return bookingResponse(bookings.save(booking));
    }

    @Transactional(readOnly = true)
    public List<BookingResponse> myBookings() {
        UserInfo user = currentUser.requireUser();
        List<Booking> result;
        if (hasRole(user, "ROLE_PROVIDER")) {
            result = bookings.findBySlot_Service_Provider_UserIdOrderByCreatedAtDesc(user.getUserId());
        } else {
            result = bookings.findByCustomer_UserIdOrderByCreatedAtDesc(user.getUserId());
        }
        return result.stream().map(this::bookingResponse).toList();
    }

    private BookingResponse bookingResponse(Booking b) {
        return new BookingResponse(b.getId(), b.getSlot().getId(), b.getSlot().getService().getId(),
                b.getSlot().getService().getName(), b.getSlot().getService().getProvider().getUsername(),
                b.getCustomer().getUsername(), b.getSlot().getStartTime(), b.getSlot().getEndTime(),
                b.getTotalPrice(), b.getStatus().name());
    }
}
