package com.opd.token_allocation.enums;

public enum TokenStatus {
    CREATED,    // waitlist
    BOOKED,
    DELAYED,    // patient arrived late
    CANCELLED,
    NO_SHOW,
    COMPLETED
}

