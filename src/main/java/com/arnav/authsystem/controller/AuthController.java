package com.arnav.authsystem.controller;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.arnav.authsystem.dto.UserInfoDto;
import com.arnav.authsystem.response.JwtResponseDTO;
import com.arnav.authsystem.service.JwtService;
import com.arnav.authsystem.service.UserDetailsServiceImpl;

import lombok.RequiredArgsConstructor;

@RestController
@RequiredArgsConstructor
@RequestMapping("/auth/v1")
public class AuthController {
    private final JwtService jwtService;
    private final UserDetailsServiceImpl userDetailsService;

    @PostMapping("/signup")
    public ResponseEntity<JwtResponseDTO> signUp(@RequestBody UserInfoDto userInfoDto) {
        boolean created = userDetailsService.signupUser(userInfoDto);
        if (!created) {
            throw new org.springframework.web.server.ResponseStatusException(
                    HttpStatus.CONFLICT, "Username already exists");
        }
        String accessToken = jwtService.generateToken(userInfoDto.getUsername());
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(JwtResponseDTO.builder().accessToken(accessToken).build());
    }
}
