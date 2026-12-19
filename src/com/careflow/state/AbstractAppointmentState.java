package com.careflow.state;

import com.careflow.util.Messages;
import com.careflow.model.AppointmentStatus;
import com.careflow.util.Result;

/** Every action is refused unless a concrete state explicitly allows it. */
abstract class AbstractAppointmentState implements AppointmentState {

    protected Result<AppointmentStatus> refuse(String action) {
        return Result.fail(Messages.get("abstract-appointment-state.cannot-the-appointment-is", action, status().label().toLowerCase()));
    }

    protected Result<AppointmentStatus> moveTo(AppointmentStatus next) {
        return Result.ok(next);
    }

    @Override
    public Result<AppointmentStatus> checkIn() {
        return refuse("check in");
    }

    @Override
    public Result<AppointmentStatus> startConsultation() {
        return refuse("start the consultation");
    }

    @Override
    public Result<AppointmentStatus> complete() {
        return refuse("complete the consultation");
    }

    @Override
    public Result<AppointmentStatus> cancel() {
        return refuse("cancel");
    }

    @Override
    public Result<AppointmentStatus> markNoShow() {
        return refuse("mark as no-show");
    }

    @Override
    public boolean canReschedule() {
        return false;
    }
}
