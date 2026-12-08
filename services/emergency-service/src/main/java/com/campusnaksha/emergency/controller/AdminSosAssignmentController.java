
package com.campusnaksha.emergency.controller;

import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.campusnaksha.emergency.dto.SosAssignmentResponse;
import com.campusnaksha.emergency.service.SosAssignmentService;

@RestController
@RequestMapping("/api/admin/sos")
@PreAuthorize("hasRole('ADMIN')")
public class AdminSosAssignmentController {

    private final SosAssignmentService assignmentService;

    public AdminSosAssignmentController(
            SosAssignmentService assignmentService
    ) {
        this.assignmentService = assignmentService;
    }

    @PostMapping("/{sosId}/assign")
    @ResponseStatus(HttpStatus.CREATED)
    public SosAssignmentResponse assignNearest(
            @PathVariable UUID sosId
    ) {
        return assignmentService.assignNearest(sosId);
    }
}
