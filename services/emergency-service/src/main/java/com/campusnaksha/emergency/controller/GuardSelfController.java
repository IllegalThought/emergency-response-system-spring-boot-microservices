
package com.campusnaksha.emergency.controller;
import java.util.UUID;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.campusnaksha.emergency.dto.GuardResponse;
import com.campusnaksha.emergency.dto.UpdateGuardLocationRequest;
import com.campusnaksha.emergency.dto.UpdateGuardStatusRequest;
import com.campusnaksha.emergency.service.GuardService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/guards/me")
@PreAuthorize("hasRole('GUARD')")
public class GuardSelfController {

    private final GuardService guardService;

    public GuardSelfController(GuardService guardService) {
        this.guardService = guardService;
    }

    @GetMapping
    public GuardResponse getMyProfile(
            @AuthenticationPrincipal Jwt jwt
    ) {
        UUID userId = UUID.fromString(jwt.getSubject());

        return guardService.getOwnProfile(userId);
    }


@PatchMapping("/status")
public GuardResponse updateMyStatus(
        @AuthenticationPrincipal Jwt jwt,
        @Valid @RequestBody UpdateGuardStatusRequest request
) {

    UUID userId =
            UUID.fromString(jwt.getSubject());

    return guardService.updateOwnStatus(
            userId,
            request
    );
}


    @PutMapping("/location")
    public GuardResponse updateMyLocation(
            @AuthenticationPrincipal Jwt jwt,
            @Valid @RequestBody UpdateGuardLocationRequest request
    ) {
        UUID userId = UUID.fromString(jwt.getSubject());

        return guardService.updateOwnLocation(
                userId,
                request
        );
    }
}
