package com.careflow.service;

import com.careflow.dto.ReportData;
import com.careflow.util.Csv;

import java.util.ArrayList;
import java.util.List;

/** Formats a report as CSV lines so it can be opened in a spreadsheet. Knows nothing about files or screens. */
public final class ReportCsvExporter {

    public List<String> toLines(ReportData report, String currency) {
        List<String> lines = new ArrayList<>();
        lines.add(Csv.formatLine("Report period", report.from().toString(), report.to().toString()));
        lines.add(Csv.formatLine("Total appointments", String.valueOf(report.totalAppointments())));
        lines.add("");
        lines.add(Csv.formatLine("Appointments by status", "Count"));
        report.appointmentsByStatus().forEach((status, count) -> lines.add(Csv.formatLine(status, String.valueOf(count))));
        lines.add("");
        lines.add(Csv.formatLine("Appointments by doctor", "Count"));
        report.appointmentsByDoctor().forEach(n -> lines.add(Csv.formatLine(n.name(), String.valueOf(n.count()))));
        lines.add("");
        lines.add(Csv.formatLine("Appointments by department", "Count"));
        report.appointmentsByDepartment().forEach(n -> lines.add(Csv.formatLine(n.name(), String.valueOf(n.count()))));
        lines.add("");
        lines.add(Csv.formatLine("Day", "Revenue (" + currency + ")"));
        report.revenueByDay().forEach(d -> lines.add(Csv.formatLine(d.day().toString(), d.amount().toPlainString())));
        lines.add(Csv.formatLine("Total revenue", report.totalRevenue().toPlainString()));
        lines.add(Csv.formatLine("Outstanding balance", report.outstandingBalance().toPlainString()));
        return lines;
    }
}
