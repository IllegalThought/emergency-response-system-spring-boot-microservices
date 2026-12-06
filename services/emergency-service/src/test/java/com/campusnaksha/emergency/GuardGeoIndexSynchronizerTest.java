
package com.campusnaksha.emergency;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.startsWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.geo.Point;
import org.springframework.data.redis.core.GeoOperations;
import org.springframework.data.redis.core.StringRedisTemplate;

import com.campusnaksha.emergency.entity.Guard;
import com.campusnaksha.emergency.entity.GuardStatus;
import com.campusnaksha.emergency.repository.GuardRepository;
import com.campusnaksha.emergency.service.GuardGeoIndexSynchronizer;

@ExtendWith(MockitoExtension.class)
class GuardGeoIndexSynchronizerTest {

    private static final String GEO_KEY =
            GuardGeoIndexSynchronizer.GEO_KEY;

    @Mock
    private GuardRepository guardRepository;

    @Mock
    private StringRedisTemplate redisTemplate;

    @Mock
    private GeoOperations<String, String> geoOperations;

    @InjectMocks
    private GuardGeoIndexSynchronizer synchronizer;

    @Test
    void freshAvailableGuardIsIndexed() {

        Guard guard = mock(Guard.class);
        UUID guardId = UUID.randomUUID();

        when(guard.getId()).thenReturn(guardId);

        when(guard.getLastLatitude())
                .thenReturn(new BigDecimal("18.457500"));

        when(guard.getLastLongitude())
                .thenReturn(new BigDecimal("73.837100"));

        when(guard.getLastLocationUpdate())
                .thenReturn(Instant.now());

        when(guardRepository.findAllByStatus(
                GuardStatus.AVAILABLE
        )).thenReturn(List.of(guard));

        when(redisTemplate.opsForGeo())
                .thenReturn(geoOperations);

        when(redisTemplate.expire(
                anyString(),
                eq(Duration.ofSeconds(45))
        )).thenReturn(true);

        synchronizer.rebuildIndex();

        verify(geoOperations).add(
                startsWith(GEO_KEY + ":build:"),
                eq(new Point(73.8371, 18.4575)),
                eq(guardId.toString())
        );

        verify(redisTemplate).rename(
                startsWith(GEO_KEY + ":build:"),
                eq(GEO_KEY)
        );
    }

    @Test
    void staleGuardIsNotIndexed() {

        Guard guard = mock(Guard.class);

        when(guard.getId())
                .thenReturn(UUID.randomUUID());

        when(guard.getLastLatitude())
                .thenReturn(new BigDecimal("18.457500"));

        when(guard.getLastLongitude())
                .thenReturn(new BigDecimal("73.837100"));

        when(guard.getLastLocationUpdate())
                .thenReturn(
                        Instant.now().minusSeconds(300)
                );

        when(guardRepository.findAllByStatus(
                GuardStatus.AVAILABLE
        )).thenReturn(List.of(guard));

        synchronizer.rebuildIndex();

        verify(redisTemplate).delete(GEO_KEY);
        verify(redisTemplate, never()).opsForGeo();
    }

    @Test
    void noAvailableGuardsRemovesIndex() {

        when(guardRepository.findAllByStatus(
                GuardStatus.AVAILABLE
        )).thenReturn(List.of());

        synchronizer.rebuildIndex();

        verify(redisTemplate).delete(GEO_KEY);
        verify(redisTemplate, never()).opsForGeo();
    }

    @Test
    void missingLocationRemovesGuardFromIndex() {

        Guard guard = mock(Guard.class);

        when(guard.getId())
                .thenReturn(UUID.randomUUID());

        when(guard.getLastLatitude())
                .thenReturn(null);

        when(guardRepository.findAllByStatus(
                GuardStatus.AVAILABLE
        )).thenReturn(List.of(guard));

        synchronizer.rebuildIndex();

        verify(redisTemplate).delete(GEO_KEY);
        verify(redisTemplate, never()).opsForGeo();
    }
}
