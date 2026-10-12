package com.campusnaksha.emergency;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.Test;

import com.campusnaksha.emergency.entity.SosStatus;

class SosStatusTest {

    @Test
    void createdCanMoveToSearching() {

        assertTrue(
                SosStatus.CREATED.canTransitionTo(
                        SosStatus.SEARCHING_FOR_GUARD
                )
        );
    }

    @Test
    void searchingCanMoveToGuardAssigned() {

        assertTrue(
                SosStatus.SEARCHING_FOR_GUARD.canTransitionTo(
                        SosStatus.GUARD_ASSIGNED
                )
        );
    }

    @Test
    void guardAssignedCanReturnToSearching() {

        assertTrue(
                SosStatus.GUARD_ASSIGNED.canTransitionTo(
                        SosStatus.SEARCHING_FOR_GUARD
                )
        );
    }

    @Test
    void acceptedCanMoveToResponding() {

        assertTrue(
                SosStatus.ACCEPTED.canTransitionTo(
                        SosStatus.RESPONDING
                )
        );
    }

    @Test
    void respondingCanMoveToResolved() {

        assertTrue(
                SosStatus.RESPONDING.canTransitionTo(
                        SosStatus.RESOLVED
                )
        );
    }

    @Test
    void resolvedIsTerminal() {

        assertTrue(SosStatus.RESOLVED.isTerminal());

        assertFalse(
                SosStatus.RESOLVED.canTransitionTo(
                        SosStatus.CREATED
                )
        );
    }

    @Test
    void cannotSkipFromCreatedToResolved() {

        assertFalse(
                SosStatus.CREATED.canTransitionTo(
                        SosStatus.RESOLVED
                )
        );
    }
}