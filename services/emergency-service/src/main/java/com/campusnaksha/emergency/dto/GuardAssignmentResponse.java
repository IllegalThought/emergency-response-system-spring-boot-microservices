
package com.campusnaksha.emergency.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

import com.campusnaksha.emergency.entity.AssignmentStatus;
import com.campusnaksha.emergency.entity.SosStatus;

public record GuardAssignmentResponse(
        UUID assignmentId,
        UUID sosId,
        String message,
        BigDecimal latitude,
        BigDecimal longitude,
        BigDecimal distanceMeters,
        AssignmentStatus assignmentStatus,
        SosStatus sosStatus,
        Instant offeredAt,
        Instant respondedAt
) {
}
