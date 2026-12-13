
package com.campusnaksha.emergency;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import org.mockito.junit.jupiter.MockitoExtension;

import com.campusnaksha.emergency.dto.SosAssignmentResponse;
import com.campusnaksha.emergency.entity.AssignmentStatus;
import com.campusnaksha.emergency.entity.SosStatus;
import com.campusnaksha.emergency.exception.NoAvailableGuardException;
import com.campusnaksha.emergency.exception.SosAssignmentConflictException;
import com.campusnaksha.emergency.repository.SosRequestRepository;
import com.campusnaksha.emergency.service.SosAssignmentService;
import com.campusnaksha.emergency.service.SosReassignmentScheduler;

@ExtendWith(MockitoExtension.class)
class SosReassignmentSchedulerTest {

    @Mock
    private SosRequestRepository sosRepository;

    @Mock
    private SosAssignmentService assignmentService;

    @InjectMocks
    private SosReassignmentScheduler scheduler;

    private SosAssignmentResponse successfulAssignment(
            UUID sosId
    ) {
        return new SosAssignmentResponse(
                UUID.randomUUID(),
                sosId,
                UUID.randomUUID(),
                AssignmentStatus.PENDING,
                SosStatus.GUARD_ASSIGNED,
                BigDecimal.valueOf(25.0),
                Instant.now()
        );
    }

    @Test
    void shouldReassignWaitingSos() {

        UUID sosId = UUID.randomUUID();

        when(sosRepository.findUnassignedIdsByStatus(
                SosStatus.SEARCHING_FOR_GUARD
        )).thenReturn(List.of(sosId));

        when(assignmentService.assignNearest(sosId))
                .thenReturn(successfulAssignment(sosId));

        scheduler.retryWaitingSosRequests();

        verify(assignmentService, times(1))
                .assignNearest(sosId);
    }

    @Test
    void shouldContinueWhenNoGuardIsAvailable() {

        UUID firstSos = UUID.randomUUID();
        UUID secondSos = UUID.randomUUID();

        when(sosRepository.findUnassignedIdsByStatus(
                SosStatus.SEARCHING_FOR_GUARD
        )).thenReturn(List.of(firstSos, secondSos));

        when(assignmentService.assignNearest(firstSos))
                .thenThrow(new NoAvailableGuardException());

        when(assignmentService.assignNearest(secondSos))
                .thenReturn(
                        successfulAssignment(secondSos)
                );

        scheduler.retryWaitingSosRequests();

        verify(assignmentService).assignNearest(firstSos);
        verify(assignmentService).assignNearest(secondSos);
    }

    @Test
    void shouldSkipAlreadyAssignedSosAndContinue() {

        UUID firstSos = UUID.randomUUID();
        UUID secondSos = UUID.randomUUID();

        when(sosRepository.findUnassignedIdsByStatus(
                SosStatus.SEARCHING_FOR_GUARD
        )).thenReturn(List.of(firstSos, secondSos));

        when(assignmentService.assignNearest(firstSos))
                .thenThrow(
                        new SosAssignmentConflictException(
                                "Already assigned"
                        )
                );

        when(assignmentService.assignNearest(secondSos))
                .thenReturn(
                        successfulAssignment(secondSos)
                );

        scheduler.retryWaitingSosRequests();

        verify(assignmentService).assignNearest(firstSos);
        verify(assignmentService).assignNearest(secondSos);
    }

    @Test
    void shouldDoNothingWhenNoSosIsWaiting() {

        when(sosRepository.findUnassignedIdsByStatus(
                SosStatus.SEARCHING_FOR_GUARD
        )).thenReturn(List.of());

        scheduler.retryWaitingSosRequests();

        verifyNoInteractions(assignmentService);
    }
}
