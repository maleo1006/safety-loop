package com.anxun.safetyloop.messaging.event;

public class HazardEventType {
    public static final String DISPATCHED = "hazard.dispatched";
    public static final String RECTIFIED = "hazard.rectified";
    public static final String REJECTED = "hazard.rejected";
    public static final String CLOSED = "hazard.closed";
    public static final String OVERDUE = "hazard.overdue";

    private HazardEventType() {}
}
