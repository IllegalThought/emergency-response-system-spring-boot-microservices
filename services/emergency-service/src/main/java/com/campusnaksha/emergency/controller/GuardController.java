
package com.campusnaksha.emergency.controller;

import java.util.List;
import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.campusnaksha.emergency.dto.CreateGuardRequest;
import com.campusnaksha.emergency.dto.GuardResponse;
import com.campusnaksha.emergency.service.GuardService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/guards")
public class GuardController {

    private final GuardService guardService;

    public GuardController(GuardService guardService) {
        this.guardService = guardService;
    }

    // Only ADMIN can create guard profiles
    
@PostMapping
@ResponseStatus(HttpStatus.CREATED)
@PreAuthorize("hasRole('ADMIN')")
public GuardResponse createGuard(
        @Valid @RequestBody CreateGuardRequest request,
        @AuthenticationPrincipal Jwt jwt
) {
    return guardService.createGuard(
            request,
            jwt.getTokenValue()
    );
}


    // Only ADMIN can list all guards
    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    public List<GuardResponse> getAllGuards() {
        return guardService.getAllGuards();
    }

    // Only ADMIN can look up any guard by ID
    @GetMapping("/{guardId}")
    @PreAuthorize("hasRole('ADMIN')")
    public GuardResponse getGuard(
            @PathVariable UUID guardId
    ) {
        return guardService.getGuard(guardId);
    }
}
