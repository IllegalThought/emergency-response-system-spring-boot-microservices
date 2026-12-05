
package com.campusnaksha.emergency.service;

import java.math.RoundingMode;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.campusnaksha.emergency.client.GuardEligibilityClient;
import com.campusnaksha.emergency.dto.CreateGuardRequest;
import com.campusnaksha.emergency.dto.GuardResponse;
import com.campusnaksha.emergency.dto.UpdateGuardLocationRequest;
import com.campusnaksha.emergency.dto.UpdateGuardStatusRequest;
import com.campusnaksha.emergency.entity.Guard;
import com.campusnaksha.emergency.entity.GuardStatus;
import com.campusnaksha.emergency.exception.GuardAlreadyExistsException;
import com.campusnaksha.emergency.exception.GuardAvailabilityException;
import com.campusnaksha.emergency.exception.GuardNotFoundException;
import com.campusnaksha.emergency.repository.GuardRepository;

@Service
public class GuardService {

    private final GuardRepository guardRepository;
    private final GuardEligibilityClient guardEligibilityClient;

    public GuardService(
            GuardRepository guardRepository,
            GuardEligibilityClient guardEligibilityClient
    ) {
        this.guardRepository = guardRepository;
        this.guardEligibilityClient = guardEligibilityClient;
    }

    // =========================================
    // CREATE GUARD PROFILE
    // =========================================

    public GuardResponse createGuard(
            CreateGuardRequest request,
            String adminAccessToken
    ) {

        UUID userId = request.userId();

        String employeeNumber =
                normalizeEmployeeNumber(
                        request.employeeNumber()
                );

        // Check if a profile already exists.
        if (guardRepository.existsByUserId(userId)) {
            throw new GuardAlreadyExistsException(
                    "A guard profile already exists for this user."
            );
        }

        // Check employee number uniqueness.
        if (guardRepository.existsByEmployeeNumber(
                employeeNumber
        )) {
            throw new GuardAlreadyExistsException(
                    "A guard with employee number '"
                            + employeeNumber
                            + "' already exists."
            );
        }

        // IMPORTANT:
        // Verify the user through Identity Service
        // BEFORE creating the guard profile.
        guardEligibilityClient.verify(
                userId,
                adminAccessToken
        );

        // Only verified GUARD accounts reach this point.
        Guard guard = new Guard();

        guard.setUserId(userId);
        guard.setEmployeeNumber(employeeNumber);
        guard.setStatus(GuardStatus.OFFLINE);

        Guard savedGuard = guardRepository.save(guard);

        return toResponse(savedGuard);
    }

    // =========================================
    // GET GUARD BY PROFILE ID
    // =========================================

    @Transactional(readOnly = true)
    public GuardResponse getGuard(UUID guardId) {

        Guard guard = guardRepository
                .findById(guardId)
                .orElseThrow(
                        () -> new GuardNotFoundException(guardId)
                );

        return toResponse(guard);
    }

    // =========================================
    // LIST ALL GUARDS
    // =========================================

    @Transactional(readOnly = true)
    public List<GuardResponse> getAllGuards() {

        return guardRepository
                .findAll()
                .stream()
                .map(this::toResponse)
                .toList();
    }

    // =========================================
    // NORMALIZE EMPLOYEE NUMBER
    // =========================================

    private String normalizeEmployeeNumber(
            String employeeNumber
    ) {

        if (employeeNumber == null) {
            return null;
        }

        return employeeNumber
                .trim()
                .toUpperCase(Locale.ROOT);
    }



@Transactional(readOnly = true)
public GuardResponse getOwnProfile(UUID userId) {

    Guard guard = guardRepository
            .findByUserId(userId)
            .orElseThrow(
                    () -> new GuardNotFoundException(userId)
            );

    return toResponse(guard);
}

@Transactional
public GuardResponse updateOwnLocation(
        UUID userId,
        UpdateGuardLocationRequest request
) {

    Guard guard = guardRepository
            .findByUserId(userId)
            .orElseThrow(
                    () -> new GuardNotFoundException(userId)
            );

    guard.setLastLatitude(
            request.latitude().setScale(
                    6,
                    RoundingMode.HALF_UP
            )
    );

    guard.setLastLongitude(
            request.longitude().setScale(
                    6,
                    RoundingMode.HALF_UP
            )
    );

    guard.setLastLocationUpdate(Instant.now());

    Guard saved = guardRepository.saveAndFlush(guard);

    return toResponse(saved);
}


private static final Duration MAX_LOCATION_AGE =
        Duration.ofMinutes(2);

// ============================================
// UPDATE OWN GUARD AVAILABILITY
// ============================================

@Transactional
public GuardResponse updateOwnStatus(
        UUID userId,
        UpdateGuardStatusRequest request
) {

    Guard guard = guardRepository
            .findByUserId(userId)
            .orElseThrow(
                    () -> new GuardNotFoundException(userId)
            );

    GuardStatus current = guard.getStatus();
    GuardStatus requested = request.status();

    // RESERVED and BUSY are controlled by
    // the SOS assignment workflow.
    if (requested == null
            || requested == GuardStatus.RESERVED
            || requested == GuardStatus.BUSY) {

        throw new GuardAvailabilityException(
                "GUARD cannot manually select status: "
                        + requested
        );
    }

    // A guard handling an emergency must not
    // override the assignment-controlled status.
    if (current == GuardStatus.RESERVED
            || current == GuardStatus.BUSY) {

        throw new GuardAvailabilityException(
                "Cannot manually change availability "
                        + "while assigned to an emergency."
        );
    }

    // Location must be present and recent
    // before marking the guard AVAILABLE.
    if (requested == GuardStatus.AVAILABLE) {

        Instant locationTime =
                guard.getLastLocationUpdate();

        Instant now = Instant.now();

        if (guard.getLastLatitude() == null
                || guard.getLastLongitude() == null
                || locationTime == null) {

            throw new GuardAvailabilityException(
                    "Update GPS location before "
                            + "becoming AVAILABLE."
            );
        }

        if (locationTime.isAfter(now)
                || locationTime.isBefore(
                        now.minus(MAX_LOCATION_AGE)
                )) {

            throw new GuardAvailabilityException(
                    "GPS location is outdated. "
                            + "Update location and retry."
            );
        }
    }

    // Repeated requests are idempotent.
    if (current == requested) {
        return toResponse(guard);
    }

    // Reuse the existing status state machine.
    if (!current.canTransitionTo(requested)) {

        throw new GuardAvailabilityException(
                "Invalid guard status transition: "
                        + current + " -> " + requested
        );
    }

    guard.setStatus(requested);

    Guard savedGuard =
            guardRepository.saveAndFlush(guard);

    return toResponse(savedGuard);
}


    // =========================================
    // MAP ENTITY TO RESPONSE
    // =========================================

    private GuardResponse toResponse(Guard guard) {

        return new GuardResponse(
                guard.getId(),
                guard.getUserId(),
                guard.getEmployeeNumber(),
                guard.getStatus(),
                guard.getLastLatitude(),
                guard.getLastLongitude(),
                guard.getLastLocationUpdate(),
                guard.getCreatedAt(),
                guard.getUpdatedAt(),
                guard.getVersion()
        );
    }
}
