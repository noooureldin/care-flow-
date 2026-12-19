package com.careflow.service.booking;

import java.time.LocalDate;
import java.time.LocalTime;

/**
 * What the rule chain evaluates. {@code ignoreAppointmentId} is the appointment
 * being rescheduled, so it does not clash with its own old slot (empty when booking).
 */
public record BookingContext(String patientId, String doctorId, LocalDate date, LocalTime time, String ignoreAppointmentId) {
}
