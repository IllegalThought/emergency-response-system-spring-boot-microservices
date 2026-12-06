
package com.campusnaksha.emergency.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

import com.campusnaksha.emergency.entity.SosStatus;

public record SosResponse(
        UUID id,
        UUID studentUserId,
        String message,
        BigDecimal latitude,
        BigDecimal longitude,
        SosStatus status,
        Instant createdAt,
        Instant updatedAt
) {
}
