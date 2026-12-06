
package com.campusnaksha.emergency;

import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import static org.mockito.ArgumentMatchers.any;
import org.mockito.Mock;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import org.mockito.junit.jupiter.MockitoExtension;

import com.campusnaksha.emergency.client.GuardEligibilityClient;
import com.campusnaksha.emergency.dto.CreateGuardRequest;
import com.campusnaksha.emergency.entity.Guard;
import com.campusnaksha.emergency.entity.GuardStatus;
import com.campusnaksha.emergency.exception.GuardAlreadyExistsException;
import com.campusnaksha.emergency.exception.GuardIdentityUnavailableException;
import com.campusnaksha.emergency.exception.InvalidGuardAccountException;
import com.campusnaksha.emergency.repository.GuardRepository;
import com.campusnaksha.emergency.service.GuardService;

@ExtendWith(MockitoExtension.class)
class GuardServiceTest {

    private static final String ADMIN_TOKEN = "test-admin-token";

    @Mock
    private GuardRepository guardRepository;

    @Mock
    private GuardEligibilityClient eligibilityClient;

    private GuardService guardService;

    @BeforeEach
    void setUp() {
        guardService = new GuardService(
                guardRepository,
                eligibilityClient
        );
    }

    @Test
    void validGuardIsSavedAsOffline() {

        UUID userId = UUID.randomUUID();

        when(guardRepository.save(any(Guard.class)))
                .thenAnswer(invocation ->
                        invocation.getArgument(0)
                );

        guardService.createGuard(
                new CreateGuardRequest(userId, "guard-001"),
                ADMIN_TOKEN
        );

        verify(eligibilityClient)
                .verify(userId, ADMIN_TOKEN);

        ArgumentCaptor<Guard> captor =
                ArgumentCaptor.forClass(Guard.class);

        verify(guardRepository).save(captor.capture());

        Guard saved = captor.getValue();

        assertEquals(userId, saved.getUserId());
        assertEquals("GUARD-001", saved.getEmployeeNumber());
        assertEquals(GuardStatus.OFFLINE, saved.getStatus());
    }

    @Test
    void invalidGuardAccountIsRejected() {

        UUID userId = UUID.randomUUID();

        doThrow(new InvalidGuardAccountException(
                "User is not a GUARD."
        )).when(eligibilityClient)
                .verify(userId, ADMIN_TOKEN);

        assertThrows(
                InvalidGuardAccountException.class,
                () -> guardService.createGuard(
                        new CreateGuardRequest(userId, "G-002"),
                        ADMIN_TOKEN
                )
        );

        verify(guardRepository, never())
                .save(any(Guard.class));
    }

    @Test
    void identityServiceFailurePreventsSaving() {

        UUID userId = UUID.randomUUID();

        doThrow(new GuardIdentityUnavailableException(
                "Identity Service unavailable."
        )).when(eligibilityClient)
                .verify(userId, ADMIN_TOKEN);

        assertThrows(
                GuardIdentityUnavailableException.class,
                () -> guardService.createGuard(
                        new CreateGuardRequest(userId, "G-003"),
                        ADMIN_TOKEN
                )
        );

        verify(guardRepository, never())
                .save(any(Guard.class));
    }

    @Test
    void duplicateUserIsRejected() {

        UUID userId = UUID.randomUUID();

        when(guardRepository.existsByUserId(userId))
                .thenReturn(true);

        assertThrows(
                GuardAlreadyExistsException.class,
                () -> guardService.createGuard(
                        new CreateGuardRequest(userId, "G-004"),
                        ADMIN_TOKEN
                )
        );

        verifyNoInteractions(eligibilityClient);

        verify(guardRepository, never())
                .save(any(Guard.class));
    }

    @Test
    void duplicateEmployeeNumberIsRejected() {

        UUID userId = UUID.randomUUID();

        when(guardRepository.existsByEmployeeNumber("G-005"))
                .thenReturn(true);

        assertThrows(
                GuardAlreadyExistsException.class,
                () -> guardService.createGuard(
                        new CreateGuardRequest(userId, "g-005"),
                        ADMIN_TOKEN
                )
        );

        verifyNoInteractions(eligibilityClient);

        verify(guardRepository, never())
                .save(any(Guard.class));
    }
}
