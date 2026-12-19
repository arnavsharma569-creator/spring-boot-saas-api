package com.arnav.authsystem.controller;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import com.arnav.authsystem.dto.ApiDtos.*;
import com.arnav.authsystem.service.SlotwiseBackendService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class SlotController {
    private final SlotwiseBackendService backend;

    @PostMapping("/services/{serviceId}/slots/generate")
    public Map<String, Integer> generate(@PathVariable Long serviceId,
            @Valid @RequestBody SlotGenerationRequest request) {
        return Map.of("createdSlots", backend.generateSlots(serviceId, request));
    }

    @GetMapping("/services/{serviceId}/slots")
    public List<SlotResponse> available(@PathVariable Long serviceId,
            @RequestParam LocalDate from, @RequestParam LocalDate to) {
        return backend.availableSlots(serviceId, from, to);
    }
}
