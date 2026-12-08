
package com.campusnaksha.emergency.service;

import java.util.List;
import java.util.UUID;

import org.springframework.stereotype.Service;

import com.campusnaksha.emergency.dto.GuardCandidateResponse;
import com.campusnaksha.emergency.dto.SosAssignmentResponse;
import com.campusnaksha.emergency.exception.NoAvailableGuardException;

@Service
public class SosAssignmentService {

    private final SosCandidateService candidateService;
    private final SosReservationTxService reservationService;

    public SosAssignmentService(
            SosCandidateService candidateService,
            SosReservationTxService reservationService
    ) {
        this.candidateService = candidateService;
        this.reservationService = reservationService;
    }

    public SosAssignmentResponse assignNearest(UUID sosId) {

        List<GuardCandidateResponse> candidates =
                candidateService.findCandidates(sosId);

        if (candidates.isEmpty()) {
            throw new NoAvailableGuardException();
        }

        return reservationService.reserve(sosId, candidates);
    }
}
