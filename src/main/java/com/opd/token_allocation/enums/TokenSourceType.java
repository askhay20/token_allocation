package com.opd.token_allocation.enums;

public enum TokenSourceType {
    EMERGENCY(1),
    PAID_PRIORITY(2),
    FOLLOW_UP(3),
    ONLINE_BOOKING(4),
    WALK_IN(5);

    private final int priority;
    TokenSourceType(int priority) {
        this.priority = priority;
    }
    public int getPriority() {
        return priority;
    }
}
