package com.careflow.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

/** Figures for one reporting period (inclusive dates). */
public record ReportData(
        LocalDate from,
        LocalDate to,
        int totalAppointments,
        Map<String, Integer> appointmentsByStatus,
        List<NamedCount> appointmentsByDoctor,
        List<NamedCount> appointmentsByDepartment,
        List<DayAmount> revenueByDay,
        BigDecimal totalRevenue,
        BigDecimal outstandingBalance,
        List<InvoiceView> unpaidInvoices) {

    public record NamedCount(String name, int count) {
    }

    public record DayAmount(LocalDate day, BigDecimal amount) {
    }
}
