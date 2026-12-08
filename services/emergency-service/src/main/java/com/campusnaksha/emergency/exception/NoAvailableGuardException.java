
package com.campusnaksha.emergency.exception;

public class NoAvailableGuardException
        extends RuntimeException {

    public NoAvailableGuardException() {
        super("No eligible guard is currently available.");
    }
}
