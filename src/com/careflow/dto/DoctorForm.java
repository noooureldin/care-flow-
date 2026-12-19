package com.careflow.dto;

import java.math.BigDecimal;
import java.time.DayOfWeek;
import java.time.LocalTime;
import java.util.Set;

public record DoctorForm(
        String fullName,
        String specialty,
        String departmentId,
        Set<DayOfWeek> workingDays,
        LocalTime workStart,
        LocalTime workEnd,
        Integer slotMinutes,
        BigDecimal fee) {
}
