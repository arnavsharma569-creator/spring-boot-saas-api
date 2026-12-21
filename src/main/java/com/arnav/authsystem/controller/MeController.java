package com.arnav.authsystem.controller;

import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.arnav.authsystem.entities.UserInfo;
import com.arnav.authsystem.service.CurrentUserService;

import lombok.RequiredArgsConstructor;

@RestController
@RequestMapping("/api/me")
@RequiredArgsConstructor
public class MeController {
    private final CurrentUserService currentUser;

    public record MeResponse(String userId, String username, String email,
                             Set<String> roles, String providerStatus) {}

    @GetMapping
    public MeResponse me() {
        UserInfo user = currentUser.requireUser();
        Set<String> roles = user.getRoles().stream()
                .map(role -> role.getName())
                .collect(Collectors.toSet());
        return new MeResponse(user.getUserId(), user.getUsername(), user.getEmail(),
                roles, user.getProviderStatus().name());
    }
}
