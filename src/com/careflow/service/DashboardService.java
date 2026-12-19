package com.careflow.service;

import com.careflow.dto.AppointmentView;
import com.careflow.dto.DashboardStats;
import com.careflow.dto.DayBar;
import com.careflow.dto.QueueSnapshot;
import com.careflow.model.Appointment;
import com.careflow.model.AppointmentStatus;
import com.careflow.model.Invoice;
import com.careflow.model.Medication;
import com.careflow.model.Payment;
import com.careflow.model.StockLevel;
import com.careflow.repository.ActivityRepository;
import com.careflow.repository.AppointmentRepository;
import com.careflow.repository.InvoiceRepository;
import com.careflow.repository.MedicationRepository;
import com.careflow.repository.PatientRepository;
import com.careflow.util.Money;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.format.TextStyle;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

/** Computes the dashboard figures from the real stored data (never from sample numbers). */
public final class DashboardService {

    private final PatientRepository patients;
    private final AppointmentRepository appointments;
    private final InvoiceRepository invoices;
    private final MedicationRepository medications;
    private final ActivityRepository activity;
    private final QueueQueryService queue;
    private final ViewAssembler views;
    private final Clock clock;

    public DashboardService(PatientRepository patients, AppointmentRepository appointments, InvoiceRepository invoices,
                            MedicationRepository medications, ActivityRepository activity,
                            QueueQueryService queue, ViewAssembler views, Clock clock) {
        this.patients = patients;
        this.appointments = appointments;
        this.invoices = invoices;
        this.medications = medications;
        this.activity = activity;
        this.queue = queue;
        this.views = views;
        this.clock = clock;
    }

    public DashboardStats stats() {
        LocalDate today = LocalDate.now(clock);
        List<Appointment> todays = appointments.findOnDate(today);
        Set<String> patientIds = new HashSet<>();
        int awaiting = 0;
        int completed = 0;
        int cancelled = 0;
        for (Appointment a : todays) {
            if (a.status() != AppointmentStatus.CANCELLED) {
                patientIds.add(a.patientId());
            }
            switch (a.status()) {
                case BOOKED -> awaiting++;
                case COMPLETED -> completed++;
                case CANCELLED -> cancelled++;
                default -> { }
            }
        }
        QueueSnapshot live = queue.snapshot(null);
        LocalDate weekStart = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.SATURDAY));
        List<AppointmentView> schedule = views.appointments(todays);
        schedule.removeIf(v -> v.appointment().status() == AppointmentStatus.CANCELLED);
        List<Medication> low = medications.find(m -> m.level() != StockLevel.IN_STOCK);
        low.sort(Comparator.comparingInt(Medication::stock));
        return new DashboardStats(patients.count(), patientIds.size(), todays.size() - cancelled, awaiting,
                live.waiting(), live.averageWaitMinutes(), completed, cancelled,
                revenueBetween(today, today), revenueBetween(weekStart, weekStart.plusDays(6)),
                weekBars(weekStart), activity.latest(8), schedule, low);
    }

    private List<DayBar> weekBars(LocalDate weekStart) {
        List<DayBar> bars = new ArrayList<>();
        for (int i = 0; i < 7; i++) {
            LocalDate day = weekStart.plusDays(i);
            List<Appointment> list = appointments.findOnDate(day);
            list.removeIf(a -> a.status() == AppointmentStatus.CANCELLED);
            int done = (int) list.stream().filter(a -> a.status() == AppointmentStatus.COMPLETED).count();
            bars.add(new DayBar(day.getDayOfWeek().getDisplayName(TextStyle.SHORT, Locale.ENGLISH), list.size(), done));
        }
        return bars;
    }

    private BigDecimal revenueBetween(LocalDate from, LocalDate to) {
        BigDecimal sum = Money.ZERO;
        for (Invoice invoice : invoices.findAll()) {
            for (Payment payment : invoice.payments()) {
                LocalDate paidOn = payment.paidAt().toLocalDate();
                if (!paidOn.isBefore(from) && !paidOn.isAfter(to)) {
                    sum = sum.add(payment.amount());
                }
            }
        }
        return Money.scale(sum);
    }
}
