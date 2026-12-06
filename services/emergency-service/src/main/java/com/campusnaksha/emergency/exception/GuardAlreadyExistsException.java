package com.campusnaksha.emergency.exception;

public class GuardAlreadyExistsException
        extends RuntimeException {

    public GuardAlreadyExistsException(String message) {
        super(message);
    }
}