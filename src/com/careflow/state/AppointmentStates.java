package com.careflow.state;

import com.careflow.model.AppointmentStatus;

import java.util.EnumMap;
import java.util.Map;

/** Factory that maps a stored status to the state object that governs it. */
public final class AppointmentStates {

    private static final Map<AppointmentStatus, AppointmentState> STATES = new EnumMap<>(AppointmentStatus.class);

    static {
        STATES.put(AppointmentStatus.BOOKED, new BookedState());
        STATES.put(AppointmentStatus.CHECKED_IN, new CheckedInState());
        STATES.put(AppointmentStatus.IN_PROGRESS, new InProgressState());
        STATES.put(AppointmentStatus.COMPLETED, new CompletedState());
        STATES.put(AppointmentStatus.CANCELLED, new CancelledState());
        STATES.put(AppointmentStatus.NO_SHOW, new NoShowState());
    }

    private AppointmentStates() {
    }

    /** States hold no data, so one shared instance per status is safe. */
    public static AppointmentState of(AppointmentStatus status) {
        return STATES.get(status);
    }
}
