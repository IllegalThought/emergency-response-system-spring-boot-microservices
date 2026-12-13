
package com.campusnaksha.emergency;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import static org.mockito.ArgumentMatchers.any;
import org.mockito.Mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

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
import com.campusnaksha.emergency.service.SosOfferExpirationTxService;
import com.campusnaksha.emergency.service.SosOfferPolicy;

@ExtendWith(MockitoExtension.class)
class SosOfferExpirationTxServiceTest {

    @Mock
    private SosAssignmentRepository assignmentRepository;

    @Mock
    private SosRequestRepository sosRepository;

    @Mock
    private GuardRepository guardRepository;

    private UUID assignmentId;
    private UUID sosId;
    private UUID guardId;

    private SosAssignment assignment;
    private SosRequest sos;
    private Guard guard;

    private SosOfferExpirationTxService service;

    @BeforeEach
    void setup() {

        assignmentId = UUID.randomUUID();
        sosId = UUID.randomUUID();
        guardId = UUID.randomUUID();

        Instant now = Instant.now();

        // Create guard.
        guard = new Guard();

        ReflectionTestUtils.setField(
                guard, "id", guardId
        );

        guard.setStatus(GuardStatus.RESERVED);
        guard.setLastLatitude(
                BigDecimal.valueOf(18.4577)
        );
        guard.setLastLongitude(
                BigDecimal.valueOf(73.8373)
        );
        guard.setLastLocationUpdate(now);

        // Create SOS.
        sos = new SosRequest();

        ReflectionTestUtils.setField(
                sos, "id", sosId
        );

        sos.setStatus(SosStatus.GUARD_ASSIGNED);
        sos.setAssignedGuard(guard);

        // Create pending assignment.
        assignment = new SosAssignment();

        ReflectionTestUtils.setField(
                assignment, "id", assignmentId
        );

        assignment.setSosRequest(sos);
        assignment.setGuard(guard);
        assignment.setStatus(AssignmentStatus.PENDING);

        ReflectionTestUtils.setField(
                assignment,
                "offeredAt",
                now.minusSeconds(45)
        );

        service = new SosOfferExpirationTxService(
                assignmentRepository,
                sosRepository,
                guardRepository,
                new SosOfferPolicy(Duration.ofSeconds(30))
        );
    }

    private void mockLockedLookup() {

        when(assignmentRepository.findLinkIds(assignmentId))
                .thenReturn(Optional.of(
                        new AssignmentLink(sosId, guardId)
                ));

        when(sosRepository.findByIdForUpdate(sosId))
                .thenReturn(Optional.of(sos));

        when(guardRepository.findByIdForUpdate(guardId))
                .thenReturn(Optional.of(guard));

        when(assignmentRepository.findByIdForUpdate(assignmentId))
                .thenReturn(Optional.of(assignment));
    }

    @Test
    void expiredOfferShouldReleaseGuard() {

        mockLockedLookup();

        boolean result = service.expireIfOverdue(assignmentId);

        assertTrue(result);

        assertEquals(
                AssignmentStatus.EXPIRED,
                assignment.getStatus()
        );

        assertEquals(
                GuardStatus.AVAILABLE,
                guard.getStatus()
        );

        assertEquals(
                SosStatus.SEARCHING_FOR_GUARD,
                sos.getStatus()
        );

        assertNull(sos.getAssignedGuard());
        assertNull(assignment.getRespondedAt());

        verify(assignmentRepository).saveAndFlush(assignment);
        verify(guardRepository).saveAndFlush(guard);
        verify(sosRepository).saveAndFlush(sos);
    }

    @Test
    void acceptedOfferShouldNotExpire() {

        assignment.setStatus(AssignmentStatus.ACCEPTED);

        mockLockedLookup();

        boolean result = service.expireIfOverdue(assignmentId);

        assertFalse(result);

        assertEquals(
                AssignmentStatus.ACCEPTED,
                assignment.getStatus()
        );

        verify(assignmentRepository, never())
                .saveAndFlush(any(SosAssignment.class));
    }

    @Test
    void freshPendingOfferShouldNotExpire() {

        ReflectionTestUtils.setField(
                assignment,
                "offeredAt",
                Instant.now().minusSeconds(5)
        );

        mockLockedLookup();

        boolean result = service.expireIfOverdue(assignmentId);

        assertFalse(result);

        assertEquals(
                AssignmentStatus.PENDING,
                assignment.getStatus()
        );

        assertEquals(
                GuardStatus.RESERVED,
                guard.getStatus()
        );
    }

    @Test
    void staleGpsShouldReleaseGuardAsOffline() {

        guard.setLastLocationUpdate(
                Instant.now().minusSeconds(300)
        );

        mockLockedLookup();

        boolean result = service.expireIfOverdue(assignmentId);

        assertTrue(result);

        assertEquals(
                AssignmentStatus.EXPIRED,
                assignment.getStatus()
        );

        assertEquals(
                GuardStatus.OFFLINE,
                guard.getStatus()
        );

        assertEquals(
                SosStatus.SEARCHING_FOR_GUARD,
                sos.getStatus()
        );
    }
}
