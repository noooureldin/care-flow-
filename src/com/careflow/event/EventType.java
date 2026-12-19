package com.careflow.event;

/** The areas of the system whose data can change. Screens subscribe to the areas they display. */
public enum EventType {
    PATIENTS,
    STAFF,
    APPOINTMENTS,
    QUEUE,
    CONSULTATIONS,
    PHARMACY,
    BILLING,
    USERS,
    SETTINGS
}
