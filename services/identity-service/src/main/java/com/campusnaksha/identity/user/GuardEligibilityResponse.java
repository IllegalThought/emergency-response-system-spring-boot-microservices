
package com.campusnaksha.identity.user;

import java.util.UUID;

public record GuardEligibilityResponse(
        UUID userId,
        UserRole role,
        boolean enabled
) {
}
