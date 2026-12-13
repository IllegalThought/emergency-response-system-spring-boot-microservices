
package com.campusnaksha.emergency.service;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import com.campusnaksha.emergency.entity.AssignmentStatus;
import com.campusnaksha.emergency.entity.SosAssignment;
import com.campusnaksha.emergency.repository.SosAssignmentRepository;

@Component
public class SosOfferExpiryScheduler {

    private static final Logger log =
            LoggerFactory.getLogger(SosOfferExpiryScheduler.class);

    private final SosAssignmentRepository assignmentRepository;
    private final SosOfferExpirationTxService expirationService;
    private final SosOfferPolicy offerPolicy;

    public SosOfferExpiryScheduler(
            SosAssignmentRepository assignmentRepository,
            SosOfferExpirationTxService expirationService,
            SosOfferPolicy offerPolicy
    ) {
        this.assignmentRepository = assignmentRepository;
        this.expirationService = expirationService;
        this.offerPolicy = offerPolicy;
    }

    @Scheduled(
            fixedDelayString =
                    "${campus.sos.expiry-scan-ms:5000}",
            initialDelayString =
                    "${campus.sos.expiry-initial-ms:2000}"
    )
    public void expireOverdueOffers() {

        // STEP 1: Calculate deadline cutoff.

        Instant cutoff = Instant.now()
                .minus(offerPolicy.timeout());

        // STEP 2: Find overdue PENDING assignments.

        List<SosAssignment> overdueAssignments =
                assignmentRepository
                        .findTop50ByStatusAndOfferedAtLessThanEqualOrderByOfferedAtAsc(
                                AssignmentStatus.PENDING,
                                cutoff
                        );

        // STEP 3: Process each assignment separately.

        for (SosAssignment snapshot : overdueAssignments) {

            UUID assignmentId = snapshot.getId();

            try {

                boolean expired =
                        expirationService.expireIfOverdue(
                                assignmentId
                        );

                if (expired) {
                    log.info(
                            "SOS assignment expired successfully: {}",
                            assignmentId
                    );
                }

            } catch (RuntimeException ex) {

                // One failed assignment must not prevent
                // processing other expired assignments.

                log.error(
                        "Failed to expire SOS assignment: {}",
                        assignmentId,
                        ex
                );
            }
        }
    }
}
