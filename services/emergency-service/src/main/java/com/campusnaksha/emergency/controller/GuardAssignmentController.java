
package com.campusnaksha.emergency.controller;

import java.util.List;
import java.util.UUID;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.campusnaksha.emergency.dto.GuardAssignmentResponse;
import com.campusnaksha.emergency.service.GuardAssignmentService;

@RestController
@RequestMapping("/api/guards/me/assignments")
@PreAuthorize("hasRole('GUARD')")
public class GuardAssignmentController {

    private final GuardAssignmentService assignmentService;

    public GuardAssignmentController(
            GuardAssignmentService assignmentService
    ) {
        this.assignmentService = assignmentService;
    }

    @GetMapping("/pending")
    public List<GuardAssignmentResponse> getPending(
            @AuthenticationPrincipal Jwt jwt
    ) {
        UUID userId = UUID.fromString(jwt.getSubject());

        return assignmentService.getPendingAssignments(userId);
    }

@PostMapping("/{assignmentId}/reject")
public GuardAssignmentResponse reject(
        @AuthenticationPrincipal Jwt jwt,
        @PathVariable UUID assignmentId
) {
    UUID userId = UUID.fromString(jwt.getSubject());

    return assignmentService.rejectAssignment(
            userId,
            assignmentId
    );
}



    @PostMapping("/{assignmentId}/accept")
    public GuardAssignmentResponse accept(
            @AuthenticationPrincipal Jwt jwt,
            @PathVariable UUID assignmentId
    ) {
        UUID userId = UUID.fromString(jwt.getSubject());

        return assignmentService.acceptAssignment(
                userId,
                assignmentId
        );
    }
}
