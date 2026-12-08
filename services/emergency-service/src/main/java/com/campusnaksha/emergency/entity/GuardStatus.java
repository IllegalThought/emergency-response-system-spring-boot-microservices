package com.campusnaksha.emergency.entity;

public enum GuardStatus {

    AVAILABLE,
    RESERVED,
    BUSY,
    OFF_DUTY,
    OFFLINE;

    public boolean canTransitionTo(
            GuardStatus next
    ) {

        if (next == null || next == this) {
            return false;
        }

        return switch (this) {

            case AVAILABLE ->
                    next == RESERVED
                    || next == OFF_DUTY
                    || next == OFFLINE;

          
case RESERVED ->
        next == AVAILABLE
        || next == BUSY
        || next == OFFLINE;


            case BUSY ->
                    next == AVAILABLE
                    || next == OFF_DUTY;

            case OFF_DUTY ->
                    next == AVAILABLE
                    || next == OFFLINE;

            case OFFLINE ->
                    next == AVAILABLE
                    || next == OFF_DUTY;
        };
    }

    public boolean isAvailableForAssignment() {
        return this == AVAILABLE;
    }
}