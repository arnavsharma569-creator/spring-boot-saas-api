package com.arnav.authsystem.service;

import java.time.DayOfWeek;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Isolation;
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

    // Always lock in ID order so two transactions cannot wait on each other.
    private void lockUsers(String... userIds) {
        Stream.of(userIds).distinct().sorted().forEach(id -> users.findByUserIdForUpdate(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found")));
    }

    private boolean fits(AppointmentSlot slot, List<Availability> windows) {
        LocalDate date = slot.getStartTime().toLocalDate();
        return windows.stream().anyMatch(w -> w.getDayOfWeek() == date.getDayOfWeek()
                && !slot.getStartTime().isBefore(date.atTime(w.getStartTime()))
                && !slot.getEndTime().isAfter(date.atTime(w.getEndTime())));
    }

    private boolean bookable(AppointmentSlot slot, List<Availability> windows) {
        return slot.getService().isActive() && fits(slot, windows)
                && Duration.between(slot.getStartTime(), slot.getEndTime()).toMinutes()
                        == slot.getService().getDurationMinutes();
    }

    // Caller must hold the provider lock. Only future slots are touched.
    private void reconcileSlots(String providerId) {
        List<Availability> windows = availability.findByProvider_UserId(providerId);
        for (AppointmentSlot slot : slots.findByService_Provider_UserIdAndStartTimeGreaterThan(providerId, LocalDateTime.now())) {
            if (bookings.existsBySlot_IdAndStatus(slot.getId(), BookingStatus.CONFIRMED)) continue;
            slot.setStatus(bookable(slot, windows) ? SlotStatus.AVAILABLE : SlotStatus.BLOCKED);
        }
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

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public ServiceResponse updateService(Long id, ServiceRequest request) {
        UserInfo provider = currentUser.requireUser();
        requireApprovedProvider(provider);
        lockUsers(provider.getUserId());
        AppointmentService entity = ownedService(id, provider);
        applyService(entity, request);
        reconcileSlots(provider.getUserId());
        return serviceResponse(services.save(entity));
    }

    private void applyService(AppointmentService entity, ServiceRequest request) {
        entity.setName(request.name().trim());
        entity.setDescription(request.description());
        entity.setPrice(request.price());
        entity.setDurationMinutes(request.durationMinutes());
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public void deactivateService(Long id) {
        UserInfo provider = currentUser.requireUser();
        requireApprovedProvider(provider);
        lockUsers(provider.getUserId());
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

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public AvailabilityResponse addAvailability(AvailabilityRequest request) {
        UserInfo provider = currentUser.requireUser();
        requireApprovedProvider(provider);
        validateTimeRange(request.startTime(), request.endTime());
        lockUsers(provider.getUserId());
        List<Availability> existing = availability.findByProvider_UserIdAndDayOfWeek(provider.getUserId(), request.dayOfWeek());
        boolean overlap = existing.stream().anyMatch(a ->
                request.startTime().isBefore(a.getEndTime()) && request.endTime().isAfter(a.getStartTime()));
        if (overlap) throw new ResponseStatusException(HttpStatus.CONFLICT, "Availability overlaps an existing period");
        Availability entity = new Availability();
        entity.setProvider(provider);
        entity.setDayOfWeek(request.dayOfWeek());
        entity.setStartTime(request.startTime());
        entity.setEndTime(request.endTime());
        Availability saved = availability.save(entity);
        reconcileSlots(provider.getUserId());
        return availabilityResponse(saved);
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public AvailabilityResponse updateAvailability(Long id, AvailabilityRequest request) {
        UserInfo provider = currentUser.requireUser();
        requireApprovedProvider(provider);
        validateTimeRange(request.startTime(), request.endTime());
        lockUsers(provider.getUserId());
        Availability entity = availability.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Availability not found"));
        if (!entity.getProvider().getUserId().equals(provider.getUserId())) throw new AccessDeniedException("Not your availability");
        boolean overlap = availability.findByProvider_UserIdAndDayOfWeek(provider.getUserId(), request.dayOfWeek()).stream()
                .filter(a -> !a.getId().equals(id))
                .anyMatch(a -> request.startTime().isBefore(a.getEndTime()) && request.endTime().isAfter(a.getStartTime()));
        if (overlap) throw new ResponseStatusException(HttpStatus.CONFLICT, "Availability overlaps an existing period");
        Set<DayOfWeek> affectedDays = EnumSet.of(entity.getDayOfWeek(), request.dayOfWeek());
        List<Availability> windows = availability.findByProvider_UserId(provider.getUserId());
        // Booked slots that are inside the current hours, noted before the hours change.
        List<AppointmentSlot> booked = slots
                .findByService_Provider_UserIdAndStartTimeGreaterThan(provider.getUserId(), LocalDateTime.now())
                .stream()
                .filter(s -> affectedDays.contains(s.getStartTime().getDayOfWeek()))
                .filter(s -> bookings.existsBySlot_IdAndStatus(s.getId(), BookingStatus.CONFIRMED))
                .filter(s -> fits(s, windows))
                .collect(Collectors.toList());

        entity.setDayOfWeek(request.dayOfWeek());
        entity.setStartTime(request.startTime());
        entity.setEndTime(request.endTime());
        Availability saved = availability.save(entity);

        List<Availability> updated = availability.findByProvider_UserId(provider.getUserId());
        if (booked.stream().anyMatch(s -> !fits(s, updated))) {
            // Throwing rolls the whole transaction back.
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Confirmed bookings fall outside the new hours. Cancel them first.");
        }
        reconcileSlots(provider.getUserId());
        return availabilityResponse(saved);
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

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public int generateSlots(Long serviceId, SlotGenerationRequest request) {
        UserInfo provider = currentUser.requireUser();
        requireApprovedProvider(provider);
        lockUsers(provider.getUserId());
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
                    AppointmentSlot slot = slots.findByService_IdAndStartTime(serviceId, cursor).orElse(null);
                    // Reuse an old slot only if no booking (even a cancelled one) points at it.
                    if (slot == null || (!slot.getEndTime().equals(end) && !bookings.existsBySlot_Id(slot.getId()))) {
                        if (slot == null) {
                            slot = new AppointmentSlot();
                            slot.setService(service);
                            slot.setStartTime(cursor);
                        }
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
        String providerId = service.getProvider().getUserId();
        String viewerId = currentUser.requireUser().getUserId();
        return slots.findByService_IdAndStartTimeGreaterThanEqualAndStartTimeLessThan(
                serviceId, from.atStartOfDay(), to.plusDays(1).atStartOfDay())
                .stream().sorted(Comparator.comparing(AppointmentSlot::getStartTime))
                .map(slot -> {
                    String status = slot.getStatus().name();
                    if (slot.getStatus() == SlotStatus.AVAILABLE &&
                            (bookings.countProviderOverlappingBookings(providerId, BookingStatus.CONFIRMED,
                                    slot.getStartTime(), slot.getEndTime()) > 0
                             || bookings.countCustomerOverlappingBookings(viewerId, BookingStatus.CONFIRMED,
                                    slot.getStartTime(), slot.getEndTime()) > 0)) {
                        status = "UNAVAILABLE";
                    }
                    return new SlotResponse(slot.getId(), slot.getService().getId(), slot.getService().getName(),
                            slot.getStartTime(), slot.getEndTime(), status);
                }).toList();
    }

    private SlotResponse slotResponse(AppointmentSlot s) {
        return new SlotResponse(s.getId(), s.getService().getId(), s.getService().getName(),
                s.getStartTime(), s.getEndTime(), s.getStatus().name());
    }

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public BookingResponse book(BookingRequest request) {
        UserInfo customer = currentUser.requireUser();
        requireRole(customer, "ROLE_CUSTOMER");

        // Read only the ID before locking, so no stale slot entity gets cached.
        String providerId = slots.findProviderId(request.slotId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Slot not found"));
        lockUsers(providerId, customer.getUserId());

        AppointmentSlot slot = slots.findById(request.slotId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Slot not found"));
        if (slot.getStatus() != SlotStatus.AVAILABLE) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Slot is no longer available");
        }
        if (!slot.getService().isActive()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Service is inactive");
        }
        if (slot.getStartTime().isBefore(LocalDateTime.now())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Cannot book a slot in the past");
        }
        if (bookings.existsBySlot_IdAndStatus(slot.getId(), BookingStatus.CONFIRMED)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Slot already has a confirmed booking");
        }
        if (bookings.countProviderOverlappingBookings(providerId, BookingStatus.CONFIRMED,
                slot.getStartTime(), slot.getEndTime()) > 0) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Provider already has a confirmed booking during this time");
        }
        if (bookings.countCustomerOverlappingBookings(customer.getUserId(), BookingStatus.CONFIRMED,
                slot.getStartTime(), slot.getEndTime()) > 0) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "You already have a booking during this time");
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

    @Transactional(isolation = Isolation.READ_COMMITTED)
    public BookingResponse cancelBooking(Long bookingId) {
        UserInfo actor = currentUser.requireUser();
        String providerId = bookings.findProviderId(bookingId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Booking not found"));
        String customerId = bookings.findCustomerId(bookingId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Booking not found"));
        lockUsers(providerId, customerId);
        Booking booking = bookings.findById(bookingId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Booking not found"));

        boolean customerOwnsBooking =
                booking.getCustomer().getUserId().equals(actor.getUserId());
        boolean providerOwnsService =
                booking.getSlot().getService().getProvider().getUserId().equals(actor.getUserId())
                && hasRole(actor, "ROLE_PROVIDER");

        if (!customerOwnsBooking && !providerOwnsService) {
            throw new AccessDeniedException("You cannot cancel this booking");
        }
        if (booking.getStatus() != BookingStatus.CONFIRMED) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Only confirmed bookings can be cancelled");
        }
        if (booking.getSlot().getStartTime().isBefore(LocalDateTime.now())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Past bookings cannot be cancelled");
        }

        booking.setStatus(BookingStatus.CANCELLED);
        booking.getSlot().setStatus(bookable(booking.getSlot(), availability.findByProvider_UserId(providerId))
                ? SlotStatus.AVAILABLE : SlotStatus.BLOCKED);
        slots.save(booking.getSlot());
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
