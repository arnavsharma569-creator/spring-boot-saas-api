package com.arnav.authsystem.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import com.arnav.authsystem.dto.ApiDtos.*;
import com.arnav.authsystem.service.SlotwiseBackendService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/bookings")
@RequiredArgsConstructor
public class BookingController {
    private final SlotwiseBackendService backend;

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public BookingResponse book(@Valid @RequestBody BookingRequest request) {
        return backend.book(request);
    }

    @GetMapping("/mine")
    public List<BookingResponse> mine() { return backend.myBookings(); }

    @PutMapping("/{bookingId}/cancel")
    public BookingResponse cancel(@PathVariable Long bookingId) {
        return backend.cancelBooking(bookingId);
    }
}
