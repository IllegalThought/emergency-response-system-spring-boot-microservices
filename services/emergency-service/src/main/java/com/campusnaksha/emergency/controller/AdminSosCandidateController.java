
package com.campusnaksha.emergency.controller;

import java.util.List;
import java.util.UUID;

import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.campusnaksha.emergency.dto.GuardCandidateResponse;
import com.campusnaksha.emergency.service.SosCandidateService;

@RestController
@RequestMapping("/api/admin/sos")
@PreAuthorize("hasRole('ADMIN')")
public class AdminSosCandidateController {

    private final SosCandidateService candidateService;

    public AdminSosCandidateController(
            SosCandidateService candidateService
    ) {
        this.candidateService = candidateService;
    }

    @GetMapping("/{sosId}/candidates")
    public List<GuardCandidateResponse> getCandidates(
            @PathVariable UUID sosId
    ) {
        return candidateService.findCandidates(sosId);
    }
}
