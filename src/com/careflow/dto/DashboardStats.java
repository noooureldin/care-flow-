package com.careflow.dto;

import com.careflow.model.ActivityEntry;
import com.careflow.model.Medication;

import java.math.BigDecimal;
import java.util.List;

public record DashboardStats(
        int registeredPatients,
        int patientsToday,
        int appointmentsToday,
        int awaitingCheckIn,
        int waitingInQueue,
        long averageWaitMinutes,
        int completedToday,
        int cancelledToday,
        BigDecimal revenueToday,
        BigDecimal revenueThisWeek,
        List<DayBar> weekBars,
        List<ActivityEntry> recentActivity,
        List<AppointmentView> todaysSchedule,
        List<Medication> lowStock) {
}
