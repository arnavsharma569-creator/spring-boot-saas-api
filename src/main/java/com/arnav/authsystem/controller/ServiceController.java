package com.arnav.authsystem.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import com.arnav.authsystem.dto.ApiDtos.*;
import com.arnav.authsystem.service.SlotwiseBackendService;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/services")
@RequiredArgsConstructor
public class ServiceController {
    private final SlotwiseBackendService backend;

    @GetMapping
    public List<ServiceResponse> list() { return backend.listServices(); }

    @GetMapping("/mine")
    public List<ServiceResponse> mine() { return backend.myServices(); }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ServiceResponse create(@Valid @RequestBody ServiceRequest request) {
        return backend.createService(request);
    }

    @PutMapping("/{id}")
    public ServiceResponse update(@PathVariable Long id, @Valid @RequestBody ServiceRequest request) {
        return backend.updateService(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deactivate(@PathVariable Long id) { backend.deactivateService(id); }
}
