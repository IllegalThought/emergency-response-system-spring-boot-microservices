
package com.campusnaksha.emergency.exception;

import java.util.UUID;

public class SosNotFoundException extends RuntimeException {

    public SosNotFoundException(UUID sosId) {
        super("SOS request not found: " + sosId);
    }
}
