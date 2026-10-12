package com.campusnaksha.emergency.entity;

public enum AssignmentStatus {

    PENDING,
    ACCEPTED,
    REJECTED,
    EXPIRED,
    CANCELLED;

    public boolean canTransitionTo(
            AssignmentStatus next
    ) {

        if (next == null || next == this) {
            return false;
        }

        return switch (this) {

            case PENDING ->
                    next == ACCEPTED
                    || next == REJECTED
                    || next == EXPIRED
                    || next == CANCELLED;

            case ACCEPTED,
                 REJECTED,
                 EXPIRED,
                 CANCELLED ->
                    false;
        };
    }

    public boolean isTerminal() {
        return this != PENDING;
    }
}