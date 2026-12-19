package com.careflow.facade;

import com.careflow.dto.AppointmentRequest;
import com.careflow.dto.AppointmentView;
import com.careflow.dto.SlotView;
import com.careflow.model.Appointment;
import com.careflow.security.Permission;
import com.careflow.security.Requires;
import com.careflow.util.Result;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

/** Slots and the life of an appointment. */
public interface AppointmentOperations {

    @Requires(Permission.APPOINTMENT_VIEW)
    Result<List<SlotView>> slots(String doctorId, LocalDate date);

    @Requires(Permission.APPOINTMENT_VIEW)
    Result<List<AppointmentView>> appointments(LocalDate from, LocalDate to, String doctorId);

    @Requires(Permission.APPOINTMENT_MANAGE)
    Result<Appointment> book(AppointmentRequest request);

    @Requires(Permission.APPOINTMENT_MANAGE)
    Result<Appointment> bookByDepartment(String patientId, String departmentId, LocalDate date, LocalTime time, String reason);

    @Requires(Permission.APPOINTMENT_MANAGE)
    Result<Appointment> reschedule(String appointmentId, LocalDate date, LocalTime time);

    @Requires(Permission.APPOINTMENT_MANAGE)
    Result<Appointment> cancelAppointment(String appointmentId);

    @Requires(Permission.APPOINTMENT_MANAGE)
    Result<Appointment> markNoShow(String appointmentId);
}
