
package com.campusnaksha.emergency.service;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

import org.springframework.data.geo.Point;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import com.campusnaksha.emergency.entity.Guard;
import com.campusnaksha.emergency.entity.GuardStatus;
import com.campusnaksha.emergency.repository.GuardRepository;

@Service
public class GuardGeoIndexSynchronizer {

    public static final String GEO_KEY =
            "campus:naksha:guards:available:geo";

    private static final Duration MAX_GPS_AGE =
            Duration.ofMinutes(2);

    private static final Duration INDEX_TTL =
            Duration.ofSeconds(45);

    private static final double REDIS_MAX_LATITUDE =
            85.05112878;

    private final GuardRepository guardRepository;
    private final StringRedisTemplate redisTemplate;

    public GuardGeoIndexSynchronizer(
            GuardRepository guardRepository,
            StringRedisTemplate redisTemplate
    ) {
        this.guardRepository = guardRepository;
        this.redisTemplate = redisTemplate;
    }

    @Scheduled(
            initialDelayString =
                    "${campus.guards.geo.initial-ms:1000}",
            fixedDelayString =
                    "${campus.guards.geo.refresh-ms:15000}"
    )
    
    public void rebuildIndex() {
System.out.println(
    "[GEO] Scheduler started: " + Instant.now()
);
        Instant now = Instant.now();
        Instant cutoff = now.minus(MAX_GPS_AGE);

        List<Guard> eligibleGuards =
                guardRepository
                        .findAllByStatus(GuardStatus.AVAILABLE)
                        .stream()
                        .filter(guard ->
                                hasFreshLocation(guard, cutoff, now)
                        )
                        .toList();
System.out.println(
    "[GEO] Eligible guard count: " + eligibleGuards.size()
);
        // If no guards are eligible, remove
        // the old geographic index.
        if (eligibleGuards.isEmpty()) {
            redisTemplate.delete(GEO_KEY);
            return;
        }

        // Build a replacement index separately
        // to avoid exposing a partially rebuilt index.
        String temporaryKey =
                GEO_KEY + ":build:" + UUID.randomUUID();

        try {

            for (Guard guard : eligibleGuards) {

                double latitude =
                        guard.getLastLatitude().doubleValue();

                double longitude =
                        guard.getLastLongitude().doubleValue();

                Point point = new Point(
                        longitude,
                        latitude
                );

                redisTemplate.opsForGeo().add(
                        temporaryKey,
                        point,
                        guard.getId().toString()
                );
            }

            // Protect against an index remaining
            // indefinitely when synchronization stops.
            Boolean expirySet = redisTemplate.expire(
                    temporaryKey,
                    INDEX_TTL
            );

            if (!Boolean.TRUE.equals(expirySet)) {
                throw new IllegalStateException(
                        "Failed to set Redis GEO index expiration."
                );
            }

            // Redis RENAME atomically replaces
            // the previous index and preserves TTL.
            redisTemplate.rename(
                    temporaryKey,
                    GEO_KEY
            );
            System.out.println(
                    "[GEO] Redis index rebuilt with "
        + eligibleGuards.size()
        + " guard(s)"

            );

        } catch (RuntimeException ex) {

            try {
                redisTemplate.delete(temporaryKey);
            } catch (RuntimeException cleanupFailure) {
                ex.addSuppressed(cleanupFailure);
            }

            throw ex;
        }
    }

    private boolean hasFreshLocation(
            Guard guard,
            Instant cutoff,
            Instant now
    ) {

        if (guard.getId() == null
                || guard.getLastLatitude() == null
                || guard.getLastLongitude() == null
                || guard.getLastLocationUpdate() == null) {
            return false;
        }

        Instant updatedAt = guard.getLastLocationUpdate();

        if (updatedAt.isBefore(cutoff)
                || updatedAt.isAfter(now)) {
            return false;
        }

        double latitude =
                guard.getLastLatitude().doubleValue();

        double longitude =
                guard.getLastLongitude().doubleValue();

        // Redis GEO latitude is limited to
        // approximately +/-85.05112878 degrees.
        return Double.isFinite(latitude)
                && Double.isFinite(longitude)
                && Math.abs(latitude) <= REDIS_MAX_LATITUDE
                && longitude >= -180
                && longitude <= 180;
    }
}
