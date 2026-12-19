package com.careflow.service;

import com.careflow.util.Messages;
import com.careflow.billing.InvoiceCalculator;
import com.careflow.dto.InvoiceView;
import com.careflow.dto.ReportData;
import com.careflow.model.Appointment;
import com.careflow.model.AppointmentStatus;
import com.careflow.model.Invoice;
import com.careflow.model.InvoiceStatus;
import com.careflow.model.Payment;
import com.careflow.repository.AppointmentRepository;
import com.careflow.repository.InvoiceRepository;
import com.careflow.util.Money;
import com.careflow.util.Result;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/** Period reports: appointments by status, doctor and department, revenue by day, and outstanding balances. */
public final class ReportService {

    private static final int MAX_DAYS = 366;

    private final AppointmentRepository appointments;
    private final InvoiceRepository invoices;
    private final InvoiceCalculator calculator;
    private final ViewAssembler views;

    public ReportService(AppointmentRepository appointments, InvoiceRepository invoices,
                         InvoiceCalculator calculator, ViewAssembler views) {
        this.appointments = appointments;
        this.invoices = invoices;
        this.calculator = calculator;
        this.views = views;
    }

    public Result<ReportData> report(LocalDate from, LocalDate to) {
        if (from == null || to == null) {
            return Result.fail(Messages.get("report-service.choose-a-start-and-an"));
        }
        if (to.isBefore(from)) {
            return Result.fail(Messages.get("report-service.the-end-date-cannot-be"));
        }
        if (from.plusDays(MAX_DAYS).isBefore(to)) {
            return Result.fail(Messages.get("report-service.a-report-can-cover-at", MAX_DAYS));
        }
        List<Appointment> period = appointments.findBetween(from, to);

        Map<String, Integer> byStatus = new LinkedHashMap<>();
        for (AppointmentStatus status : AppointmentStatus.values()) {
            byStatus.put(status.label(), 0);
        }
        Map<String, Integer> byDoctor = new TreeMap<>();
        Map<String, Integer> byDepartment = new TreeMap<>();
        for (Appointment a : period) {
            byStatus.merge(a.status().label(), 1, Integer::sum);
            if (a.status() != AppointmentStatus.CANCELLED) {
                byDoctor.merge(views.doctorName(a.doctorId()), 1, Integer::sum);
                byDepartment.merge(views.departmentName(a.doctorId()), 1, Integer::sum);
            }
        }

        Map<LocalDate, BigDecimal> revenue = new TreeMap<>();
        for (LocalDate d = from; !d.isAfter(to); d = d.plusDays(1)) {
            revenue.put(d, Money.ZERO);
        }
        BigDecimal total = Money.ZERO;
        BigDecimal outstanding = Money.ZERO;
        List<InvoiceView> unpaid = new ArrayList<>();
        for (Invoice invoice : invoices.findAll()) {
            for (Payment payment : invoice.payments()) {
                LocalDate day = payment.paidAt().toLocalDate();
                if (!day.isBefore(from) && !day.isAfter(to)) {
                    revenue.merge(day, payment.amount(), BigDecimal::add);
                    total = total.add(payment.amount());
                }
            }
            InvoiceView view = views.invoice(invoice);
            LocalDate created = invoice.createdAt().toLocalDate();
            if (view.totals().status() != InvoiceStatus.PAID && !created.isBefore(from) && !created.isAfter(to)) {
                outstanding = outstanding.add(view.totals().remaining());
                unpaid.add(view);
            }
        }
        unpaid.sort(Comparator.comparing((InvoiceView v) -> v.totals().remaining()).reversed());

        List<ReportData.DayAmount> days = new ArrayList<>();
        revenue.forEach((day, amount) -> days.add(new ReportData.DayAmount(day, Money.scale(amount))));
        return Result.ok(new ReportData(from, to, period.size(), byStatus, ranked(byDoctor), ranked(byDepartment),
                days, Money.scale(total), Money.scale(outstanding), unpaid));
    }

    private List<ReportData.NamedCount> ranked(Map<String, Integer> counts) {
        List<ReportData.NamedCount> list = new ArrayList<>();
        counts.forEach((name, count) -> list.add(new ReportData.NamedCount(name, count)));
        list.sort(Comparator.comparingInt(ReportData.NamedCount::count).reversed().thenComparing(ReportData.NamedCount::name));
        return list;
    }
}
