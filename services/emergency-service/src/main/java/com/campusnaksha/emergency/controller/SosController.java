
package com.campusnaksha.emergency.controller;

import java.util.List;
import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.campusnaksha.emergency.dto.CreateSosRequest;
import com.campusnaksha.emergency.dto.SosResponse;
import com.campusnaksha.emergency.service.SosService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/sos")
@PreAuthorize("hasRole('STUDENT')")
public class SosController {

    private final SosService sosService;

    public SosController(SosService sosService) {
        this.sosService = sosService;
    }

    // =========================================
    // CREATE SOS
    // =========================================

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public SosResponse createSos(
            @AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody CreateSosRequest request
    ) {

        UUID studentUserId =
                UUID.fromString(jwt.getSubject());

        return sosService.createSos(
                studentUserId,
                request
        );
    }

    // =========================================
    // GET MY SOS HISTORY
    // =========================================

    @GetMapping("/mine")
    public List<SosResponse> getMySosRequests(
            @AuthenticationPrincipal Jwt jwt
    ) {

        UUID studentUserId =
                UUID.fromString(jwt.getSubject());

        return sosService.getMySosRequests(
                studentUserId
        );
    }
}
