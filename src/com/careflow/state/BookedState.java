package com.careflow.state;

import com.careflow.model.AppointmentStatus;
import com.careflow.util.Result;

final class BookedState extends AbstractAppointmentState {

    @Override
    public AppointmentStatus status() {
        return AppointmentStatus.BOOKED;
    }

    @Override
    public Result<AppointmentStatus> checkIn() {
        return moveTo(AppointmentStatus.CHECKED_IN);
    }

    @Override
    public Result<AppointmentStatus> cancel() {
        return moveTo(AppointmentStatus.CANCELLED);
    }

    @Override
    public Result<AppointmentStatus> markNoShow() {
        return moveTo(AppointmentStatus.NO_SHOW);
    }

    @Override
    public boolean canReschedule() {
        return true;
    }
}
