package com.campusnaksha.emergency.exception;

import java.util.UUID;

public class GuardNotFoundException
        extends RuntimeException {

    public GuardNotFoundException(UUID guardId) {
        super("Guard not found with id: " + guardId);
    }
}