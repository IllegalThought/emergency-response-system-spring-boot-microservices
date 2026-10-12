package com.campusnaksha.emergency;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.Test;

import com.campusnaksha.emergency.entity.AssignmentStatus;

class AssignmentStatusTest {

    @Test
    void pendingCanBeAccepted() {

        assertTrue(
                AssignmentStatus.PENDING.canTransitionTo(
                        AssignmentStatus.ACCEPTED
                )
        );
    }

    @Test
    void pendingCanBeRejected() {

        assertTrue(
                AssignmentStatus.PENDING.canTransitionTo(
                        AssignmentStatus.REJECTED
                )
        );
    }

    @Test
    void pendingCanExpire() {

        assertTrue(
                AssignmentStatus.PENDING.canTransitionTo(
                        AssignmentStatus.EXPIRED
                )
        );
    }

    @Test
    void acceptedIsTerminal() {

        assertTrue(
                AssignmentStatus.ACCEPTED.isTerminal()
        );

        assertFalse(
                AssignmentStatus.ACCEPTED.canTransitionTo(
                        AssignmentStatus.REJECTED
                )
        );
    }
}