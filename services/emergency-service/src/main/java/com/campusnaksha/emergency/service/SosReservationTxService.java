
package com.campusnaksha.emergency.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.campusnaksha.emergency.dto.GuardCandidateResponse;
import com.campusnaksha.emergency.dto.SosAssignmentResponse;
import com.campusnaksha.emergency.entity.AssignmentStatus;
import com.campusnaksha.emergency.entity.Guard;
import com.campusnaksha.emergency.entity.SosAssignment;
import com.campusnaksha.emergency.entity.SosRequest;
import com.campusnaksha.emergency.entity.SosStatus;
import com.campusnaksha.emergency.exception.NoAvailableGuardException;
import com.campusnaksha.emergency.exception.SosAssignmentConflictException;
import com.campusnaksha.emergency.exception.SosNotFoundException;
import com.campusnaksha.emergency.repository.GuardRepository;
import com.campusnaksha.emergency.repository.SosAssignmentRepository;
import com.campusnaksha.emergency.repository.SosRequestRepository;

@Service
public class SosReservationTxService {

    private static final Duration MAX_GPS_AGE =
            Duration.ofMinutes(2);

    private final SosRequestRepository sosRepository;
    private final GuardRepository guardRepository;
    private final SosAssignmentRepository assignmentRepository;

    public SosReservationTxService(
            SosRequestRepository sosRepository,
            GuardRepository guardRepository,
            SosAssignmentRepository assignmentRepository
    ) {
        this.sosRepository = sosRepository;
        this.guardRepository = guardRepository;
        this.assignmentRepository = assignmentRepository;
    }

    @Transactional
    public SosAssignmentResponse reserve(
            UUID sosId,
            List<GuardCandidateResponse> candidates
    ) {

        // Lock the SOS row to prevent duplicate assignment.
        SosRequest sos = sosRepository
                .findByIdForUpdate(sosId)
                .orElseThrow(() ->
                        new SosNotFoundException(sosId)
                );

        if (sos.getStatus() != SosStatus.CREATED
                || sos.getAssignedGuard() != null) {

            throw new SosAssignmentConflictException(
                    "SOS is not eligible for a new assignment."
            );
        }

        Instant now = Instant.now();
        Instant cutoff = now.minus(MAX_GPS_AGE);

        // Candidates are already ordered nearest first.
        for (GuardCandidateResponse candidate : candidates) {

            // Atomic conditional database update.
            int updated = guardRepository.reserveIfAvailable(
                    candidate.guardId(),
                    cutoff,
                    now
            );

            if (updated != 1) {
                // Guard was taken or became ineligible.
                // Try the next candidate.
                continue;
            }

            Guard guard = guardRepository
                    .findById(candidate.guardId())
                    .orElseThrow();

            // Follow the existing SOS state machine.
            if (!sos.getStatus().canTransitionTo(
                    SosStatus.SEARCHING_FOR_GUARD)) {
                throw new SosAssignmentConflictException(
                        "Invalid SOS transition."
                );
            }

            sos.setStatus(SosStatus.SEARCHING_FOR_GUARD);

            if (!sos.getStatus().canTransitionTo(
                    SosStatus.GUARD_ASSIGNED)) {
                throw new SosAssignmentConflictException(
                        "Cannot mark SOS as assigned."
                );
            }

            sos.setStatus(SosStatus.GUARD_ASSIGNED);
            sos.setAssignedGuard(guard);

            SosAssignment assignment = new SosAssignment();

            assignment.setSosRequest(sos);
            assignment.setGuard(guard);
            assignment.setStatus(AssignmentStatus.PENDING);

            assignment.setDistanceMeters(
                    BigDecimal.valueOf(candidate.distanceMeters())
                            .setScale(2, RoundingMode.HALF_UP)
            );

            SosAssignment saved =
                    assignmentRepository.saveAndFlush(assignment);

            sosRepository.saveAndFlush(sos);

            return new SosAssignmentResponse(
                    saved.getId(),
                    sosId,
                    guard.getId(),
                    saved.getStatus(),
                    sos.getStatus(),
                    saved.getDistanceMeters(),
                    saved.getOfferedAt()
            );
        }

        // Transaction rolls back. No partial reservation.
        throw new NoAvailableGuardException();
    }
}
