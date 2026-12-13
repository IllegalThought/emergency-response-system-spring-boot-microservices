
package com.campusnaksha.emergency.service;

import java.util.List;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import com.campusnaksha.emergency.dto.SosAssignmentResponse;
import com.campusnaksha.emergency.entity.SosStatus;
import com.campusnaksha.emergency.exception.NoAvailableGuardException;
import com.campusnaksha.emergency.exception.SosAssignmentConflictException;
import com.campusnaksha.emergency.exception.SosNotFoundException;
import com.campusnaksha.emergency.repository.SosRequestRepository;

@Component
public class SosReassignmentScheduler {

    private static final Logger log =
            LoggerFactory.getLogger(
                    SosReassignmentScheduler.class
            );

    private final SosRequestRepository sosRepository;
    private final SosAssignmentService assignmentService;

    public SosReassignmentScheduler(
            SosRequestRepository sosRepository,
            SosAssignmentService assignmentService
    ) {
        this.sosRepository = sosRepository;
        this.assignmentService = assignmentService;
    }

    @Scheduled(
            fixedDelayString =
                    "${campus.sos.reassignment-scan-ms:5000}",
            initialDelayString =
                    "${campus.sos.reassignment-initial-ms:7000}"
    )
    public void retryWaitingSosRequests() {

        // STEP 1: Find SOS requests waiting for guards.
        List<UUID> waitingSosIds =
                sosRepository.findUnassignedIdsByStatus(
                        SosStatus.SEARCHING_FOR_GUARD
                );

        if (waitingSosIds.isEmpty()) {
            return;
        }

        log.debug(
                "Checking {} SOS requests for reassignment",
                waitingSosIds.size()
        );

        // STEP 2: Process each waiting SOS.
        for (UUID sosId : waitingSosIds) {

            try {

                // STEP 3: Reuse the existing assignment flow.
                // It performs Redis GEO candidate lookup,
                // rejected/expired guard filtering, and
                // atomic guard reservation.
                SosAssignmentResponse assignment =
                        assignmentService.assignNearest(sosId);

                // STEP 4: Log successful reassignment.
                log.info(
                        "SOS {} automatically reassigned "
                                + "to guard {}. Assignment: {}",
                        sosId,
                        assignment.guardId(),
                        assignment.assignmentId()
                );

            } catch (NoAvailableGuardException ex) {

                // No eligible guards currently available.
                // Keep the SOS in SEARCHING_FOR_GUARD
                // for the next scheduler attempt.
                log.debug(
                        "No eligible guard currently "
                                + "available for SOS {}",
                        sosId
                );

            } catch (SosAssignmentConflictException ex) {

                // Another operation might already have
                // assigned a guard to this SOS.
                log.debug(
                        "SOS {} is no longer eligible "
                                + "for reassignment",
                        sosId
                );

            } catch (SosNotFoundException ex) {

                // SOS may have been removed.
                log.warn(
                        "SOS {} no longer exists",
                        sosId
                );

            } catch (RuntimeException ex) {

                // An error for one SOS should not stop
                // processing other waiting requests.
                log.error(
                        "Automatic reassignment failed "
                                + "for SOS {}",
                        sosId,
                        ex
                );
            }
        }
    }
}
