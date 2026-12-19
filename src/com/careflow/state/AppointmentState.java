package com.careflow.state;

import com.careflow.model.AppointmentStatus;
import com.careflow.util.Result;

/**
 * State pattern: the lifecycle of an appointment.
 *
 * <p>Every state decides for itself which actions it allows and which status
 * follows. The services never contain an {@code if (status == ...)} ladder;
 * they ask the current state. A new status means a new state class.
 *
 * <pre>
 *  BOOKED -> CHECKED_IN -> IN_PROGRESS -> COMPLETED
 *     |          |
 *     +----------+--> CANCELLED / NO_SHOW
 * </pre>
 */
public interface AppointmentState {

    AppointmentStatus status();

    Result<AppointmentStatus> checkIn();

    Result<AppointmentStatus> startConsultation();

    Result<AppointmentStatus> complete();

    Result<AppointmentStatus> cancel();

    Result<AppointmentStatus> markNoShow();

    /** Only an appointment that has not started may be moved to another slot. */
    boolean canReschedule();
}
