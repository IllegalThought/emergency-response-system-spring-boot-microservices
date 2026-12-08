
package com.campusnaksha.emergency.service;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import java.util.stream.Stream;

import org.springframework.data.geo.Distance;
import org.springframework.data.geo.GeoResult;
import org.springframework.data.geo.GeoResults;
import org.springframework.data.redis.connection.RedisGeoCommands;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.domain.geo.GeoReference;
import org.springframework.data.redis.domain.geo.Metrics;
import org.springframework.stereotype.Service;

import com.campusnaksha.emergency.dto.GuardCandidateResponse;
import com.campusnaksha.emergency.entity.Guard;
import com.campusnaksha.emergency.entity.GuardStatus;
import com.campusnaksha.emergency.entity.SosRequest;
import com.campusnaksha.emergency.exception.SosNotFoundException;
import com.campusnaksha.emergency.repository.GuardRepository;
import com.campusnaksha.emergency.repository.SosRequestRepository;
@Service
public class SosCandidateService {

    private static final double SEARCH_RADIUS_METERS = 2000.0;
    private static final long MAX_CANDIDATES = 10;
    private static final Duration MAX_GPS_AGE =
            Duration.ofMinutes(2);

    private final SosRequestRepository sosRepository;
    private final GuardRepository guardRepository;
    private final StringRedisTemplate redisTemplate;

    public SosCandidateService(
            SosRequestRepository sosRepository,
            GuardRepository guardRepository,
            StringRedisTemplate redisTemplate
    ) {
        this.sosRepository = sosRepository;
        this.guardRepository = guardRepository;
        this.redisTemplate = redisTemplate;
    }

    public List<GuardCandidateResponse> findCandidates(
            UUID sosId
    ) {

        SosRequest sos = sosRepository.findById(sosId)
                .orElseThrow(() ->
                        new SosNotFoundException(sosId)
                );

        // Redis coordinates use longitude first.
        double longitude = sos.getLongitude().doubleValue();
        double latitude = sos.getLatitude().doubleValue();

        var searchArgs =
                RedisGeoCommands.GeoSearchCommandArgs
                        .newGeoSearchArgs()
                        .includeDistance()
                        .sortAscending()
                        .limit(MAX_CANDIDATES);

        GeoResults<RedisGeoCommands.GeoLocation<String>> results =
                redisTemplate.opsForGeo().search(
                        GuardGeoIndexSynchronizer.GEO_KEY,
                        GeoReference.<String>fromCoordinate(
                                longitude,
                                latitude
                        ),
                        new Distance(
                                SEARCH_RADIUS_METERS,
                                Metrics.METERS
                        ),
                        searchArgs
                );

        if (results == null || results.getContent().isEmpty()) {
            return List.of();
        }

        Instant now = Instant.now();

        return results.getContent()
                .stream()
                .flatMap(result -> validatedCandidate(result, now))
                .toList();
    }

    private Stream<GuardCandidateResponse> validatedCandidate(
            GeoResult<RedisGeoCommands.GeoLocation<String>> result,
            Instant now
    ) {

        UUID guardId;

        try {
            guardId = UUID.fromString(
                    result.getContent().getName()
            );
        } catch (IllegalArgumentException ex) {
            return Stream.empty();
        }

        return guardRepository.findById(guardId)
                .filter(guard -> isEligible(guard, now))
                .stream()
                .map(guard -> new GuardCandidateResponse(
                        guard.getId(),
                        result.getDistance().getValue()
                ));
    }

    private boolean isEligible(Guard guard, Instant now) {

        if (guard.getStatus() != GuardStatus.AVAILABLE) {
            return false;
        }

        if (guard.getLastLatitude() == null
                || guard.getLastLongitude() == null
                || guard.getLastLocationUpdate() == null) {
            return false;
        }

        Instant lastUpdate = guard.getLastLocationUpdate();

        return !lastUpdate.isAfter(now)
                && !lastUpdate.isBefore(
                        now.minus(MAX_GPS_AGE)
                );
    }
}
