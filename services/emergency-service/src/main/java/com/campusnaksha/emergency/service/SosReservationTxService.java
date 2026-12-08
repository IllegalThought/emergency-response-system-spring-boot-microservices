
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

    private static final Duration LOCATION_MAX_AGE =
            Duration.ofMinutes(2);

    private static final List<AssignmentStatus> EXCLUDED_STATUSES =
            List.of(
                    AssignmentStatus.REJECTED,
                    AssignmentStatus.EXPIRED
            );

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

        // STEP 1: Lock the SOS row.
        // Prevents concurrent requests from assigning
        // multiple guards to the same SOS.

        SosRequest sos = sosRepository.findByIdForUpdate(sosId)
                .orElseThrow(() ->
                        new SosNotFoundException(sosId)
                );

        // STEP 2: Validate SOS eligibility.

        if (sos.getStatus() != SosStatus.CREATED
                || sos.getAssignedGuard() != null) {

            throw new SosAssignmentConflictException(
                    "SOS is not eligible for a new assignment."
            );
        }

        // STEP 3: Validate candidate list.

        if (candidates == null || candidates.isEmpty()) {
            throw new NoAvailableGuardException();
        }

        Instant now = Instant.now();
        Instant cutoff = now.minus(LOCATION_MAX_AGE);

        // STEP 4: Iterate through candidates.
        // Assumes candidates are sorted by nearest distance.

        for (GuardCandidateResponse candidate : candidates) {

            // STEP 5: Validate candidate data.

            if (candidate == null
                    || candidate.guardId() == null
                    || !Double.isFinite(candidate.distanceMeters())
                    || candidate.distanceMeters() < 0) {

                continue;
            }

            UUID guardId = candidate.guardId();

            // STEP 6: Check whether this guard has already
            // rejected or timed out for this specific SOS.
            //
            // A rejected/expired guard must not receive
            // the same SOS offer again.

            boolean previouslyDeclined =
                    assignmentRepository
                            .existsBySosRequestIdAndGuardIdAndStatusIn(
                                    sosId,
                                    guardId,
                                    EXCLUDED_STATUSES
                            );

            if (previouslyDeclined) {
                continue;
            }

            // STEP 7: Atomically reserve the guard.
            //
            // The repository update must only succeed when:
            // - Guard is AVAILABLE
            // - Guard location is fresh
            //
            // This prevents double reservation.

            int updated = guardRepository.reserveIfAvailable(
                    guardId,
                    cutoff,
                    now
            );

            if (updated != 1) {
                continue;
            }

            // STEP 8: Retrieve the reserved guard.

            Guard guard = guardRepository.findById(guardId)
                    .orElseThrow(() ->
                            new IllegalStateException(
                                    "Reserved guard not found: " + guardId
                            )
                    );

            // STEP 9: Update SOS status.

            sos.setStatus(SosStatus.GUARD_ASSIGNED);
            sos.setAssignedGuard(guard);

            // STEP 10: Create assignment.

            SosAssignment assignment = new SosAssignment();

            assignment.setSosRequest(sos);
            assignment.setGuard(guard);
            assignment.setStatus(AssignmentStatus.PENDING);

            assignment.setDistanceMeters(
                    BigDecimal.valueOf(candidate.distanceMeters())
                            .setScale(2, RoundingMode.HALF_UP)
            );

            // STEP 11: Save assignment and SOS.
            //
            // Both operations run inside one transaction.
            // Any runtime failure rolls back the transaction.

            SosAssignment savedAssignment =
                    assignmentRepository.saveAndFlush(assignment);

            sosRepository.saveAndFlush(sos);

            // STEP 12: Return successful reservation.

            return new SosAssignmentResponse(
                    savedAssignment.getId(),
                    sos.getId(),
                    guard.getId(),
                    savedAssignment.getStatus(),
                    sos.getStatus(),
                    savedAssignment.getDistanceMeters(),
                    savedAssignment.getOfferedAt()
            );
        }

        // STEP 13: No eligible candidate was reserved.

        throw new NoAvailableGuardException();
    }
}
