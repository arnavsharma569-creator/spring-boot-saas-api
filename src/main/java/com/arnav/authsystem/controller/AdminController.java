package com.arnav.authsystem.controller;

import java.util.List;
import java.util.Map;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import com.arnav.authsystem.entities.UserInfo;
import com.arnav.authsystem.service.SlotwiseBackendService;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/admin")
@RequiredArgsConstructor
@PreAuthorize("hasAuthority('ROLE_ADMIN')")
public class AdminController {
    private final SlotwiseBackendService backend;

    @GetMapping("/provider-applications")
    public List<Map<String, Object>> pendingApplications() {
        return backend.pendingProviders().stream().map(u -> Map.<String, Object>of(
                "userId", u.getUserId(), "username", u.getUsername(),
                "email", u.getEmail() == null ? "" : u.getEmail(), "providerStatus", u.getProviderStatus().name())).toList();
    }

    @PutMapping("/provider-applications/{userId}/approve")
    public String approve(@PathVariable String userId) {
        return backend.reviewProvider(userId, true);
    }

    @PutMapping("/provider-applications/{userId}/reject")
    public String reject(@PathVariable String userId) {
        return backend.reviewProvider(userId, false);
    }
}
