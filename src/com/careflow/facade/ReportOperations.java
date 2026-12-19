package com.careflow.facade;

import com.careflow.dto.DashboardStats;
import com.careflow.dto.ReportData;
import com.careflow.security.Permission;
import com.careflow.security.Requires;
import com.careflow.util.Result;
import java.time.LocalDate;
import java.util.List;

/** Dashboard figures and period reports. */
public interface ReportOperations {

    @Requires(Permission.DASHBOARD_VIEW)
    Result<DashboardStats> dashboard();

    @Requires(Permission.REPORTS_VIEW)
    Result<ReportData> report(LocalDate from, LocalDate to);

    @Requires(Permission.REPORTS_VIEW)
    Result<List<String>> exportReport(LocalDate from, LocalDate to);
}
