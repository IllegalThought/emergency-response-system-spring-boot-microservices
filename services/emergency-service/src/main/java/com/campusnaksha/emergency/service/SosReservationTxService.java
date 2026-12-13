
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

        // STEP 1: Lock SOS to prevent concurrent assignments.
        SosRequest sos = sosRepository.findByIdForUpdate(sosId)
                .orElseThrow(() ->
                        new SosNotFoundException(sosId)
                );

        // STEP 2: Allow initial assignment and reassignment.
        SosStatus currentStatus = sos.getStatus();

        boolean eligibleStatus =
                currentStatus == SosStatus.CREATED
                || currentStatus == SosStatus.SEARCHING_FOR_GUARD;

        if (!eligibleStatus || sos.getAssignedGuard() != null) {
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

        // STEP 4: Iterate nearest-first candidates.
        for (GuardCandidateResponse candidate : candidates) {

            // STEP 5: Validate candidate.
            if (candidate == null
                    || candidate.guardId() == null
                    || !Double.isFinite(candidate.distanceMeters())
                    || candidate.distanceMeters() < 0) {
                continue;
            }

            UUID guardId = candidate.guardId();

            // STEP 6: Exclude previously rejected or
            // expired offers for this specific SOS.
            boolean previouslyRejectedOrExpired =
                    assignmentRepository
                            .existsBySosRequestIdAndGuardIdAndStatusIn(
                                    sosId,
                                    guardId,
                                    EXCLUDED_STATUSES
                            );

            if (previouslyRejectedOrExpired) {
                continue;
            }

            // STEP 7: Atomically reserve AVAILABLE guard
            // with fresh GPS information.
            int updated = guardRepository.reserveIfAvailable(
                    guardId,
                    cutoff,
                    now
            );

            if (updated != 1) {
                continue;
            }

            // STEP 8: Load reserved guard.
            Guard guard = guardRepository.findById(guardId)
                    .orElseThrow(() ->
                            new IllegalStateException(
                                    "Reserved guard not found: " + guardId
                            )
                    );

            // STEP 9: Follow SOS state machine.
            // CREATED -> SEARCHING_FOR_GUARD -> GUARD_ASSIGNED
            // Or SEARCHING_FOR_GUARD -> GUARD_ASSIGNED

            if (sos.getStatus() == SosStatus.CREATED) {

                if (!sos.getStatus().canTransitionTo(
                        SosStatus.SEARCHING_FOR_GUARD)) {
                    throw new SosAssignmentConflictException(
                            "SOS cannot enter SEARCHING_FOR_GUARD."
                    );
                }

                sos.setStatus(SosStatus.SEARCHING_FOR_GUARD);
            }

            if (!sos.getStatus().canTransitionTo(
                    SosStatus.GUARD_ASSIGNED)) {
                throw new SosAssignmentConflictException(
                        "SOS cannot transition to GUARD_ASSIGNED."
                );
            }

            sos.setStatus(SosStatus.GUARD_ASSIGNED);
            sos.setAssignedGuard(guard);

            // STEP 10: Create PENDING assignment.
            SosAssignment assignment = new SosAssignment();

            assignment.setSosRequest(sos);
            assignment.setGuard(guard);
            assignment.setStatus(AssignmentStatus.PENDING);

            assignment.setDistanceMeters(
                    BigDecimal.valueOf(candidate.distanceMeters())
                            .setScale(2, RoundingMode.HALF_UP)
            );

            // STEP 11: Save inside the same transaction.
            SosAssignment savedAssignment =
                    assignmentRepository.saveAndFlush(assignment);

            sosRepository.saveAndFlush(sos);

            // STEP 12: Return assignment response.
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

        // STEP 13: No eligible guards remaining.
        throw new NoAvailableGuardException();
    }
}
