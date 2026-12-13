
package com.campusnaksha.emergency.service;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.campusnaksha.emergency.dto.AssignmentLink;
import com.campusnaksha.emergency.dto.GuardAssignmentResponse;
import com.campusnaksha.emergency.entity.AssignmentStatus;
import com.campusnaksha.emergency.entity.Guard;
import com.campusnaksha.emergency.entity.GuardStatus;
import com.campusnaksha.emergency.entity.SosAssignment;
import com.campusnaksha.emergency.entity.SosRequest;
import com.campusnaksha.emergency.entity.SosStatus;
import com.campusnaksha.emergency.exception.AssignmentNotFoundException;
import com.campusnaksha.emergency.exception.AssignmentResponseConflictException;
import com.campusnaksha.emergency.exception.GuardNotFoundException;
import com.campusnaksha.emergency.repository.GuardRepository;
import com.campusnaksha.emergency.repository.SosAssignmentRepository;
import com.campusnaksha.emergency.repository.SosRequestRepository;

@Service
public class GuardAssignmentService {

    private final GuardRepository guardRepository;
    private final SosAssignmentRepository assignmentRepository;
    private final SosRequestRepository sosRepository;
    private final SosOfferPolicy offerPolicy;
public GuardAssignmentService(
        GuardRepository guardRepository,
        SosAssignmentRepository assignmentRepository,
        SosRequestRepository sosRepository,
        SosOfferPolicy offerPolicy
) {
    this.guardRepository = guardRepository;
    this.assignmentRepository = assignmentRepository;
    this.sosRepository = sosRepository;
    this.offerPolicy = offerPolicy;
}

    @Transactional(readOnly = true)
    public List<GuardAssignmentResponse> getPendingAssignments(
            UUID userId
    ) {

        Guard guard = guardRepository.findByUserId(userId)
                .orElseThrow(
                        () -> new GuardNotFoundException(userId)
                );

        return assignmentRepository
                .findByGuardIdAndStatusOrderByOfferedAtDesc(
                        guard.getId(),
                        AssignmentStatus.PENDING
                )
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional
    public GuardAssignmentResponse acceptAssignment(
            UUID userId,
            UUID assignmentId
    ) {

        // Initial lookup to determine the SOS and guard IDs.
        // This is not the authoritative state check.
AssignmentLink link = assignmentRepository
        .findLinkIds(assignmentId)
        .orElseThrow(AssignmentNotFoundException::new);

UUID sosId = link.sosId();
UUID guardId = link.guardId();

        // Maintain consistent locking order:
        // SOS -> Guard -> Assignment.
        SosRequest sos = sosRepository
                .findByIdForUpdate(sosId)
                .orElseThrow(AssignmentNotFoundException::new);

        Guard guard = guardRepository
                .findByIdForUpdate(guardId)
                .orElseThrow(AssignmentNotFoundException::new);

        SosAssignment assignment = assignmentRepository
                .findByIdForUpdate(assignmentId)
                .orElseThrow(AssignmentNotFoundException::new);

        // The authenticated GUARD must own this profile.
        if (!guard.getUserId().equals(userId)) {
            throw new AccessDeniedException(
                    "You cannot respond to another guard's assignment."
            );
        }

        if (assignment.getStatus() != AssignmentStatus.PENDING) {
            throw new AssignmentResponseConflictException(
                    "Assignment is no longer pending."
            );
        }
        // Prevent acceptance after the offer deadline,
// even before the expiry scheduler has run.

if (offerPolicy.hasExpired(
        assignment.getOfferedAt(),
        Instant.now()
)) {

    throw new AssignmentResponseConflictException(
            "Assignment offer has expired."
    );
}

        if (guard.getStatus() != GuardStatus.RESERVED) {
            throw new AssignmentResponseConflictException(
                    "Guard is not reserved for this assignment."
            );
        }

        if (sos.getStatus() != SosStatus.GUARD_ASSIGNED
                || sos.getAssignedGuard() == null
                || !sos.getAssignedGuard().getId().equals(guardId)
                || !assignment.getSosRequest().getId().equals(sosId)
                || !assignment.getGuard().getId().equals(guardId)) {

            throw new AssignmentResponseConflictException(
                    "SOS and assignment state do not match."
            );
        }

        if (!assignment.getStatus().canTransitionTo(
                AssignmentStatus.ACCEPTED)
                || !guard.getStatus().canTransitionTo(
                        GuardStatus.BUSY)
                || !sos.getStatus().canTransitionTo(
                        SosStatus.ACCEPTED)) {

            throw new AssignmentResponseConflictException(
                    "Invalid assignment state transition."
            );
        }

        assignment.setStatus(AssignmentStatus.ACCEPTED);
        assignment.setRespondedAt(Instant.now());

        guard.setStatus(GuardStatus.BUSY);
        sos.setStatus(SosStatus.ACCEPTED);

        // All three records are updated in one transaction.
        assignmentRepository.saveAndFlush(assignment);
        guardRepository.saveAndFlush(guard);
        sosRepository.saveAndFlush(sos);

        return toResponse(assignment);
    }


@Transactional
public GuardAssignmentResponse rejectAssignment(
        UUID userId,
        UUID assignmentId
) {

    // Initial lookup only to identify related records.
    AssignmentLink link = assignmentRepository
        .findLinkIds(assignmentId)
        .orElseThrow(AssignmentNotFoundException::new);

UUID sosId = link.sosId();
UUID guardId = link.guardId();

    // Use the same lock order as acceptance:
    // SOS -> Guard -> Assignment.
    SosRequest sos = sosRepository
            .findByIdForUpdate(sosId)
            .orElseThrow(AssignmentNotFoundException::new);

    Guard guard = guardRepository
            .findByIdForUpdate(guardId)
            .orElseThrow(AssignmentNotFoundException::new);

    SosAssignment assignment = assignmentRepository
            .findByIdForUpdate(assignmentId)
            .orElseThrow(AssignmentNotFoundException::new);

    // Only the assigned guard may reject.
    if (!guard.getUserId().equals(userId)) {
        throw new AccessDeniedException(
                "You cannot reject another guard's assignment."
        );
    }

    if (assignment.getStatus() != AssignmentStatus.PENDING) {
        throw new AssignmentResponseConflictException(
                "Assignment is no longer pending."
        );
    }

    if (guard.getStatus() != GuardStatus.RESERVED) {
        throw new AssignmentResponseConflictException(
                "Guard is not reserved."
        );
    }

    if (sos.getStatus() != SosStatus.GUARD_ASSIGNED
            || sos.getAssignedGuard() == null
            || !sos.getAssignedGuard().getId().equals(guardId)
            || !assignment.getSosRequest().getId().equals(sosId)
            || !assignment.getGuard().getId().equals(guardId)) {
        throw new AssignmentResponseConflictException(
                "SOS and assignment records do not match."
        );
    }

    if (!assignment.getStatus().canTransitionTo(
            AssignmentStatus.REJECTED)
            || !sos.getStatus().canTransitionTo(
                    SosStatus.SEARCHING_FOR_GUARD)) {
        throw new AssignmentResponseConflictException(
                "Invalid rejection transition."
        );
    }

    Instant now = Instant.now();

    // Return to AVAILABLE only with recent GPS.
    Instant lastGps = guard.getLastLocationUpdate();

    boolean freshGps =
            guard.getLastLatitude() != null
            && guard.getLastLongitude() != null
            && lastGps != null
            && !lastGps.isAfter(now)
            && !lastGps.isBefore(
                    now.minus(Duration.ofMinutes(2))
            );

    GuardStatus releaseStatus = freshGps
            ? GuardStatus.AVAILABLE
            : GuardStatus.OFFLINE;

    if (!guard.getStatus().canTransitionTo(releaseStatus)) {
        throw new AssignmentResponseConflictException(
                "Invalid guard release transition."
        );
    }

    // Update all three entities together.
    assignment.setStatus(AssignmentStatus.REJECTED);
    assignment.setRespondedAt(now);

    guard.setStatus(releaseStatus);

    sos.setStatus(SosStatus.SEARCHING_FOR_GUARD);
    sos.setAssignedGuard(null);

    assignmentRepository.saveAndFlush(assignment);
    guardRepository.saveAndFlush(guard);
    sosRepository.saveAndFlush(sos);

    return toResponse(assignment);
}


    private GuardAssignmentResponse toResponse(
            SosAssignment assignment
    ) {

        SosRequest sos = assignment.getSosRequest();

        return new GuardAssignmentResponse(
                assignment.getId(),
                sos.getId(),
                sos.getMessage(),
                sos.getLatitude(),
                sos.getLongitude(),
                assignment.getDistanceMeters(),
                assignment.getStatus(),
                sos.getStatus(),
                assignment.getOfferedAt(),
                assignment.getRespondedAt()
        );
    }
}
