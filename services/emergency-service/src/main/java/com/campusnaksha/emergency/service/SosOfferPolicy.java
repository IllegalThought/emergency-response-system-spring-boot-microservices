
package com.campusnaksha.emergency.service;

import java.time.Duration;
import java.time.Instant;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

@Component
public class SosOfferPolicy {

    private final Duration timeout;

    public SosOfferPolicy(
            @Value("${campus.sos.offer-timeout:PT30S}")
            Duration timeout
    ) {

        if (timeout == null
                || timeout.isNegative()
                || timeout.isZero()) {

            throw new IllegalArgumentException(
                    "SOS offer timeout must be positive."
            );
        }

        this.timeout = timeout;
    }

    public Duration timeout() {
        return timeout;
    }

    public boolean hasExpired(
            Instant offeredAt,
            Instant now
    ) {

        if (offeredAt == null) {
            return true;
        }

        return !offeredAt.plus(timeout).isAfter(now);
    }
}
