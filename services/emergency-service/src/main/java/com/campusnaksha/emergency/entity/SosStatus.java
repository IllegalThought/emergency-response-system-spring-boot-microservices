package com.campusnaksha.emergency.entity;

public enum SosStatus {

    CREATED,
    SEARCHING_FOR_GUARD,
    GUARD_ASSIGNED,
    ACCEPTED,
    RESPONDING,
    RESOLVED,
    CANCELLED,
    NO_GUARD_AVAILABLE;

    public boolean canTransitionTo(SosStatus next) {

        if (next == null || next == this) {
            return false;
        }

        return switch (this) {

            case CREATED ->
                    next == SEARCHING_FOR_GUARD
                    || next == CANCELLED;

            case SEARCHING_FOR_GUARD ->
                    next == GUARD_ASSIGNED
                    || next == NO_GUARD_AVAILABLE
                    || next == CANCELLED;

            case GUARD_ASSIGNED ->
                    next == ACCEPTED
                    || next == SEARCHING_FOR_GUARD
                    || next == CANCELLED;

            case ACCEPTED ->
                    next == RESPONDING;

            case RESPONDING ->
                    next == RESOLVED;

            case RESOLVED,
                 CANCELLED,
                 NO_GUARD_AVAILABLE ->
                    false;
        };
    }

    public boolean isTerminal() {
        return this == RESOLVED
                || this == CANCELLED
                || this == NO_GUARD_AVAILABLE;
    }
}