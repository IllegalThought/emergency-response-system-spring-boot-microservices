
package com.campusnaksha.emergency;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import static org.mockito.ArgumentMatchers.any;
import org.mockito.Mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import org.mockito.junit.jupiter.MockitoExtension;

import com.campusnaksha.emergency.client.GuardEligibilityClient;
import com.campusnaksha.emergency.dto.UpdateGuardStatusRequest;
import com.campusnaksha.emergency.entity.Guard;
import com.campusnaksha.emergency.entity.GuardStatus;
import com.campusnaksha.emergency.exception.GuardAvailabilityException;
import com.campusnaksha.emergency.repository.GuardRepository;
import com.campusnaksha.emergency.service.GuardService;

@ExtendWith(MockitoExtension.class)
class GuardAvailabilityServiceTest {

    @Mock
    private GuardRepository guardRepository;

    @Mock
    private GuardEligibilityClient eligibilityClient;

    private GuardService guardService;

    private UUID userId;
    private Guard guard;

    @BeforeEach
    void setUp() {
        guardService = new GuardService(
                guardRepository,
                eligibilityClient
        );

        userId = UUID.randomUUID();

        guard = new Guard();
        guard.setUserId(userId);
        guard.setEmployeeNumber("GUARD-001");
        guard.setStatus(GuardStatus.OFFLINE);
    }

    private void mockGuardLookup() {
        when(guardRepository.findByUserId(userId))
                .thenReturn(Optional.of(guard));
    }

    private void setFreshLocation() {
        guard.setLastLatitude(
                new BigDecimal("18.457500")
        );
        guard.setLastLongitude(
                new BigDecimal("73.837100")
        );
        guard.setLastLocationUpdate(Instant.now());
    }

    @Test
    void offlineGuardCanBecomeAvailableWithFreshGps() {

        setFreshLocation();
        mockGuardLookup();

        when(guardRepository.saveAndFlush(any(Guard.class)))
                .thenAnswer(invocation ->
                        invocation.getArgument(0)
                );

        var response = guardService.updateOwnStatus(
                userId,
                new UpdateGuardStatusRequest(
                        GuardStatus.AVAILABLE
                )
        );

        assertEquals(
                GuardStatus.AVAILABLE,
                response.status()
        );

        verify(guardRepository).saveAndFlush(guard);
    }

    @Test
    void guardCannotBecomeAvailableWithoutGps() {

        mockGuardLookup();

        assertThrows(
                GuardAvailabilityException.class,
                () -> guardService.updateOwnStatus(
                        userId,
                        new UpdateGuardStatusRequest(
                                GuardStatus.AVAILABLE
                        )
                )
        );

        verify(guardRepository, never())
                .saveAndFlush(any(Guard.class));
    }

    @Test
    void staleGpsCannotMakeGuardAvailable() {

        setFreshLocation();

        guard.setLastLocationUpdate(
                Instant.now().minusSeconds(300)
        );

        mockGuardLookup();

        assertThrows(
                GuardAvailabilityException.class,
                () -> guardService.updateOwnStatus(
                        userId,
                        new UpdateGuardStatusRequest(
                                GuardStatus.AVAILABLE
                        )
                )
        );

        verify(guardRepository, never())
                .saveAndFlush(any(Guard.class));
    }

    @Test
    void guardCannotManuallyBecomeReserved() {

        mockGuardLookup();

        assertThrows(
                GuardAvailabilityException.class,
                () -> guardService.updateOwnStatus(
                        userId,
                        new UpdateGuardStatusRequest(
                                GuardStatus.RESERVED
                        )
                )
        );

        verify(guardRepository, never())
                .saveAndFlush(any(Guard.class));
    }

    @Test
    void busyGuardCannotChangeOwnAvailability() {

        guard.setStatus(GuardStatus.BUSY);

        mockGuardLookup();

        assertThrows(
                GuardAvailabilityException.class,
                () -> guardService.updateOwnStatus(
                        userId,
                        new UpdateGuardStatusRequest(
                                GuardStatus.OFF_DUTY
                        )
                )
        );

        verify(guardRepository, never())
                .saveAndFlush(any(Guard.class));
    }

    @Test
    void availableGuardCanGoOffline() {

        guard.setStatus(GuardStatus.AVAILABLE);

        mockGuardLookup();

        when(guardRepository.saveAndFlush(any(Guard.class)))
                .thenAnswer(invocation ->
                        invocation.getArgument(0)
                );

        var response = guardService.updateOwnStatus(
                userId,
                new UpdateGuardStatusRequest(
                        GuardStatus.OFFLINE
                )
        );

        assertEquals(
                GuardStatus.OFFLINE,
                response.status()
        );
    }

    @Test
    void repeatedOfflineRequestDoesNotSaveAgain() {

        mockGuardLookup();

        var response = guardService.updateOwnStatus(
                userId,
                new UpdateGuardStatusRequest(
                        GuardStatus.OFFLINE
                )
        );

        assertEquals(
                GuardStatus.OFFLINE,
                response.status()
        );

        verify(guardRepository, never())
                .saveAndFlush(any(Guard.class));
    }
}
