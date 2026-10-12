package com.campusnaksha.emergency;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.Test;

import com.campusnaksha.emergency.entity.GuardStatus;

class GuardStatusTest {

    @Test
    void availableGuardCanBeReserved() {

        assertTrue(
                GuardStatus.AVAILABLE.canTransitionTo(
                        GuardStatus.RESERVED
                )
        );
    }

    @Test
    void reservedGuardCanBecomeBusy() {

        assertTrue(
                GuardStatus.RESERVED.canTransitionTo(
                        GuardStatus.BUSY
                )
        );
    }

    @Test
    void rejectedReservationCanReturnToAvailable() {

        assertTrue(
                GuardStatus.RESERVED.canTransitionTo(
                        GuardStatus.AVAILABLE
                )
        );
    }

    @Test
    void busyGuardCannotBeReservedAgain() {

        assertFalse(
                GuardStatus.BUSY.canTransitionTo(
                        GuardStatus.RESERVED
                )
        );
    }

    @Test
    void onlyAvailableStatusIsAssignable() {

        assertTrue(
                GuardStatus.AVAILABLE
                        .isAvailableForAssignment()
        );

        assertFalse(
                GuardStatus.BUSY
                        .isAvailableForAssignment()
        );
    }
}