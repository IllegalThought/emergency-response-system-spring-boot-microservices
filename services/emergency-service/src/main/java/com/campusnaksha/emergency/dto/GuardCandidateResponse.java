
package com.campusnaksha.emergency.dto;

import java.util.UUID;

public record GuardCandidateResponse(
        UUID guardId,
        double distanceMeters
) {
}
