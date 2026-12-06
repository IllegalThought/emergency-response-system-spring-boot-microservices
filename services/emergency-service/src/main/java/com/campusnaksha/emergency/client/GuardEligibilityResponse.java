
package com.campusnaksha.emergency.client;

import java.util.UUID;

public record GuardEligibilityResponse(
        UUID userId,
        String role,
        boolean enabled
) {
}
