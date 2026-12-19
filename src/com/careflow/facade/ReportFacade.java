package com.careflow.facade;

import com.careflow.dto.DashboardStats;
import com.careflow.dto.ReportData;
import com.careflow.service.DashboardService;
import com.careflow.service.ReportCsvExporter;
import com.careflow.service.ReportService;
import com.careflow.service.SettingsService;
import com.careflow.util.Result;
import java.time.LocalDate;
import java.util.List;

/** The dashboard and reports operations: hands each request to the service that owns it. */
final class ReportFacade implements ReportOperations {

    private final DashboardService dashboard;
    private final ReportCsvExporter exporter;
    private final ReportService reports;
    private final SettingsService settings;

    ReportFacade(DashboardService dashboard, ReportCsvExporter exporter, ReportService reports, SettingsService settings) {
        this.dashboard = dashboard;
        this.exporter = exporter;
        this.reports = reports;
        this.settings = settings;
    }

    @Override
    public Result<DashboardStats> dashboard() {
        return Result.ok(dashboard.stats());
    }

    @Override
    public Result<ReportData> report(LocalDate from, LocalDate to) {
        return reports.report(from, to);
    }

    @Override
    public Result<List<String>> exportReport(LocalDate from, LocalDate to) {
        return reports.report(from, to).map(r -> exporter.toLines(r, settings.text(SettingsService.CURRENCY)));
    }
}
