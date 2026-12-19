package com.careflow.test;

import com.careflow.model.AppointmentStatus;
import com.careflow.state.AppointmentStates;

import static com.careflow.model.AppointmentStatus.BOOKED;
import static com.careflow.model.AppointmentStatus.CANCELLED;
import static com.careflow.model.AppointmentStatus.CHECKED_IN;
import static com.careflow.model.AppointmentStatus.COMPLETED;
import static com.careflow.model.AppointmentStatus.IN_PROGRESS;
import static com.careflow.model.AppointmentStatus.NO_SHOW;

/** Every legal and illegal appointment transition. */
public class StateMachineTest {

    private static AppointmentStatus checkIn(AppointmentStatus s) {
        return Check.ok(AppointmentStates.of(s).checkIn());
    }

    @Test
    public void happyPathFollowsTheLifecycle() {
        Check.equal(CHECKED_IN, checkIn(BOOKED));
        Check.equal(IN_PROGRESS, Check.ok(AppointmentStates.of(CHECKED_IN).startConsultation()));
        Check.equal(COMPLETED, Check.ok(AppointmentStates.of(IN_PROGRESS).complete()));
    }

    @Test
    public void bookedAndCheckedInCanBeCancelled() {
        Check.equal(CANCELLED, Check.ok(AppointmentStates.of(BOOKED).cancel()));
        Check.equal(CANCELLED, Check.ok(AppointmentStates.of(CHECKED_IN).cancel()));
    }

    @Test
    public void noShowIsReachableFromBookedAndCheckedIn() {
        Check.equal(NO_SHOW, Check.ok(AppointmentStates.of(BOOKED).markNoShow()));
        Check.equal(NO_SHOW, Check.ok(AppointmentStates.of(CHECKED_IN).markNoShow()));
    }

    @Test
    public void terminalStatesAcceptNothing() {
        for (AppointmentStatus terminal : new AppointmentStatus[]{COMPLETED, CANCELLED, NO_SHOW}) {
            Check.that(AppointmentStates.of(terminal).checkIn().isFailure(), terminal + " check in");
            Check.that(AppointmentStates.of(terminal).startConsultation().isFailure(), terminal + " start");
            Check.that(AppointmentStates.of(terminal).complete().isFailure(), terminal + " complete");
            Check.that(AppointmentStates.of(terminal).cancel().isFailure(), terminal + " cancel");
            Check.that(AppointmentStates.of(terminal).markNoShow().isFailure(), terminal + " no-show");
        }
    }

    @Test
    public void stepsCannotBeSkipped() {
        Check.that(AppointmentStates.of(BOOKED).startConsultation().isFailure(), "booked cannot start");
        Check.that(AppointmentStates.of(BOOKED).complete().isFailure(), "booked cannot complete");
        Check.that(AppointmentStates.of(CHECKED_IN).complete().isFailure(), "checked in cannot complete");
    }

    @Test
    public void consultationInProgressCannotBeCancelled() {
        Check.rejected(AppointmentStates.of(IN_PROGRESS).cancel(), "in progress");
        Check.that(AppointmentStates.of(IN_PROGRESS).markNoShow().isFailure(), "in progress cannot be a no-show");
    }
}
