
package com.campusnaksha.emergency.dto;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

import com.campusnaksha.emergency.entity.AssignmentStatus;
import com.campusnaksha.emergency.entity.SosStatus;

public record SosAssignmentResponse(
        UUID assignmentId,
        UUID sosId,
        UUID guardId,
        AssignmentStatus assignmentStatus,
        SosStatus sosStatus,
        BigDecimal distanceMeters,
        Instant offeredAt
) {
}
