package com.campusnaksha.emergency.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

import com.campusnaksha.emergency.entity.GuardStatus;

public record GuardResponse(

        UUID id,
        UUID userId,
        String employeeNumber,
        GuardStatus status,
        BigDecimal lastLatitude,
        BigDecimal lastLongitude,
        Instant lastLocationUpdate,
        Instant createdAt,
        Instant updatedAt,
        Long version
) {
}