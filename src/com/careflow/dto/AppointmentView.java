package com.careflow.dto;

import com.careflow.model.Appointment;

/** An appointment together with the names the screens need to show. */
public record AppointmentView(Appointment appointment, String patientName, String doctorName, String departmentName) {
}
