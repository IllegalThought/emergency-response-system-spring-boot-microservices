
package com.campusnaksha.emergency;

import java.time.Duration;
import java.time.Instant;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.campusnaksha.emergency.service.SosOfferPolicy;

class SosOfferPolicyTest {

    private SosOfferPolicy policy;

    private final Instant now =
            Instant.parse("2026-12-08T10:00:00Z");

    @BeforeEach
    void setup() {
        policy = new SosOfferPolicy(
                Duration.ofSeconds(30)
        );
    }

    @Test
    void offerShouldNotExpireBeforeDeadline() {

        Instant offeredAt = now.minusSeconds(20);

        assertFalse(
                policy.hasExpired(offeredAt, now)
        );
    }

    @Test
    void offerShouldExpireAtDeadline() {

        Instant offeredAt = now.minusSeconds(30);

        assertTrue(
                policy.hasExpired(offeredAt, now)
        );
    }

    @Test
    void offerShouldExpireAfterDeadline() {

        Instant offeredAt = now.minusSeconds(45);

        assertTrue(
                policy.hasExpired(offeredAt, now)
        );
    }

    @Test
    void missingOfferTimestampShouldBeExpired() {

        assertTrue(
                policy.hasExpired(null, now)
        );
    }

    @Test
    void invalidTimeoutShouldBeRejected() {

        assertThrows(
                IllegalArgumentException.class,
                () -> new SosOfferPolicy(Duration.ZERO)
        );
    }
}
