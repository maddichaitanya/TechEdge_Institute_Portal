package com.techedge.portal.entity;

import java.util.Set;

public enum EnrollmentStatus {
    APPLIED, APPROVED, REJECTED, ACTIVE, COMPLETED, DROPPED;

    /** The only legal next statuses. Anything else is a 409. */
    public Set<EnrollmentStatus> allowedNext() {
        return switch (this) {
            case APPLIED   -> Set.of(APPROVED, REJECTED);
            case APPROVED  -> Set.of(ACTIVE);
            case ACTIVE    -> Set.of(COMPLETED, DROPPED);
            case REJECTED, COMPLETED, DROPPED -> Set.of();
        };
    }

    public boolean canMoveTo(EnrollmentStatus next) {
        return allowedNext().contains(next);
    }

    /** Statuses in which the student occupies a seat. */
    public boolean holdsSeat() {
        return this == APPROVED || this == ACTIVE;
    }
}