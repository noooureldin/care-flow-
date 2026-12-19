package com.careflow.dto;

import java.time.LocalDate;
import java.time.LocalTime;

public record AppointmentRequest(String patientId, String doctorId, LocalDate date, LocalTime time, String reason) {
}
