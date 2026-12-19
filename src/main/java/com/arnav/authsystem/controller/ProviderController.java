package com.arnav.authsystem.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import com.arnav.authsystem.dto.ApiDtos.ProviderApplicationRequest;
import com.arnav.authsystem.service.SlotwiseBackendService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/providers")
@RequiredArgsConstructor
public class ProviderController {
    private final SlotwiseBackendService backend;

    @PostMapping("/application")
    @ResponseStatus(HttpStatus.CREATED)
    public String apply(@Valid @RequestBody ProviderApplicationRequest request) {
        return backend.applyAsProvider(request);
    }
}
