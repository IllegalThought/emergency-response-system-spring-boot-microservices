
package com.campusnaksha.emergency.exception;

public class GuardIdentityUnavailableException
        extends RuntimeException {

    public GuardIdentityUnavailableException(String message) {
        super(message);
    }

    public GuardIdentityUnavailableException(
            String message,
            Throwable cause
    ) {
        super(message, cause);
    }
}
