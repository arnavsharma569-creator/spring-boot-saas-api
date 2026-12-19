package com.arnav.authsystem.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import com.arnav.authsystem.dto.ApiDtos.*;
import com.arnav.authsystem.service.SlotwiseBackendService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/availability")
@RequiredArgsConstructor
public class AvailabilityController {
    private final SlotwiseBackendService backend;

    @GetMapping("/mine")
    public List<AvailabilityResponse> mine() { return backend.myAvailability(); }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public AvailabilityResponse create(@Valid @RequestBody AvailabilityRequest request) {
        return backend.addAvailability(request);
    }

    @PutMapping("/{id}")
    public AvailabilityResponse update(@PathVariable Long id, @Valid @RequestBody AvailabilityRequest request) {
        return backend.updateAvailability(id, request);
    }
}
