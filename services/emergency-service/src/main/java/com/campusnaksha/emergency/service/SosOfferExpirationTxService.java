
package com.campusnaksha.emergency.service;

import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.campusnaksha.emergency.dto.AssignmentLink;
import com.campusnaksha.emergency.entity.AssignmentStatus;
import com.campusnaksha.emergency.entity.Guard;
import com.campusnaksha.emergency.entity.GuardStatus;
import com.campusnaksha.emergency.entity.SosAssignment;
import com.campusnaksha.emergency.entity.SosRequest;
import com.campusnaksha.emergency.entity.SosStatus;
import com.campusnaksha.emergency.repository.GuardRepository;
import com.campusnaksha.emergency.repository.SosAssignmentRepository;
import com.campusnaksha.emergency.repository.SosRequestRepository;

@Service
public class SosOfferExpirationTxService {

    private static final Duration GPS_MAX_AGE =
            Duration.ofMinutes(2);

    private final SosAssignmentRepository assignmentRepository;
    private final SosRequestRepository sosRepository;
    private final GuardRepository guardRepository;
    private final SosOfferPolicy offerPolicy;

    public SosOfferExpirationTxService(
            SosAssignmentRepository assignmentRepository,
            SosRequestRepository sosRepository,
            GuardRepository guardRepository,
            SosOfferPolicy offerPolicy
    ) {
        this.assignmentRepository = assignmentRepository;
        this.sosRepository = sosRepository;
        this.guardRepository = guardRepository;
        this.offerPolicy = offerPolicy;
    }

    @Transactional
    public boolean expireIfOverdue(UUID assignmentId) {

        // STEP 1: Find the related SOS and Guard IDs.
        // Do not load the managed assignment entity
        // before acquiring the database locks.

        AssignmentLink link = assignmentRepository
                .findLinkIds(assignmentId)
                .orElse(null);

        if (link == null) {
            return false;
        }

        UUID sosId = link.sosId();
        UUID guardId = link.guardId();

        // STEP 2: Lock all related database rows.
        // Always follow:
        // SOS -> Guard -> Assignment

        SosRequest sos = sosRepository
                .findByIdForUpdate(sosId)
                .orElseThrow(() ->
                        new IllegalStateException(
                                "SOS not found: " + sosId
                        )
                );

        Guard guard = guardRepository
                .findByIdForUpdate(guardId)
                .orElseThrow(() ->
                        new IllegalStateException(
                                "Guard not found: " + guardId
                        )
                );

        SosAssignment assignment = assignmentRepository
                .findByIdForUpdate(assignmentId)
                .orElseThrow(() ->
                        new IllegalStateException(
                                "Assignment not found: "
                                        + assignmentId
                        )
                );

        Instant now = Instant.now();

        // STEP 3: Check whether the offer is still
        // PENDING and the deadline has passed.
        //
        // If another transaction already accepted or
        // rejected it, do nothing.

        if (assignment.getStatus() != AssignmentStatus.PENDING) {
            return false;
        }

        if (!offerPolicy.hasExpired(
                assignment.getOfferedAt(),
                now
        )) {
            return false;
        }

        // STEP 4: Verify the assignment still belongs
        // to the locked SOS and guard.

        boolean validRelationship =
                assignment.getSosRequest().getId().equals(sosId)
                && assignment.getGuard().getId().equals(guardId)
                && sos.getAssignedGuard() != null
                && sos.getAssignedGuard().getId().equals(guardId);

        if (!validRelationship
                || sos.getStatus() != SosStatus.GUARD_ASSIGNED
                || guard.getStatus() != GuardStatus.RESERVED) {

            throw new IllegalStateException(
                    "Inconsistent pending SOS assignment: "
                            + assignmentId
            );
        }

        // STEP 5: Check if the guard has fresh GPS.
        //
        // Only release to AVAILABLE when GPS is
        // no older than two minutes.

        Instant lastGps = guard.getLastLocationUpdate();

        boolean freshGps =
                guard.getLastLatitude() != null
                && guard.getLastLongitude() != null
                && lastGps != null
                && !lastGps.isAfter(now)
                && !lastGps.isBefore(
                        now.minus(GPS_MAX_AGE)
                );

        GuardStatus releasedStatus = freshGps
                ? GuardStatus.AVAILABLE
                : GuardStatus.OFFLINE;

        // STEP 6: Validate state transitions.

        if (!assignment.getStatus().canTransitionTo(
                AssignmentStatus.EXPIRED)) {

            throw new IllegalStateException(
                    "Invalid assignment expiration transition."
            );
        }

        if (!guard.getStatus().canTransitionTo(
                releasedStatus)) {

            throw new IllegalStateException(
                    "Invalid guard release transition."
            );
        }

        if (!sos.getStatus().canTransitionTo(
                SosStatus.SEARCHING_FOR_GUARD)) {

            throw new IllegalStateException(
                    "Invalid SOS reassignment transition."
            );
        }

        // STEP 7: Expire assignment.

        assignment.setStatus(AssignmentStatus.EXPIRED);

        // Do not set respondedAt.
        // The guard did not actively respond.

        // STEP 8: Release guard.

        guard.setStatus(releasedStatus);

        // STEP 9: Return SOS to searching state.

        sos.setAssignedGuard(null);
        sos.setStatus(SosStatus.SEARCHING_FOR_GUARD);

        // STEP 10: Persist all changes inside
        // the same database transaction.

        assignmentRepository.saveAndFlush(assignment);
        guardRepository.saveAndFlush(guard);
        sosRepository.saveAndFlush(sos);

        return true;
    }
}
