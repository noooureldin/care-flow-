package com.careflow.repository;

import com.careflow.model.Appointment;
import com.careflow.model.AppointmentStatus;

import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;

public final class AppointmentRepository extends CsvRepository<Appointment> {

    public AppointmentRepository() {
        super("appointments", "A-", 1001, 4);
    }

    @Override
    protected String[] header() {
        return new String[]{"id", "patientId", "doctorId", "date", "startTime", "durationMinutes", "status",
                "reason", "createdAt"};
    }

    @Override
    protected String[] toRow(Appointment a) {
        return Row.of(a.id(), a.patientId(), a.doctorId(), a.date(), a.startTime(), a.durationMinutes(),
                a.status(), a.reason(), a.createdAt());
    }

    @Override
    protected Appointment fromRow(Row r) {
        return new Appointment(r.text(0), r.text(1), r.text(2), r.date(3), r.time(4), r.integer(5),
                r.choice(AppointmentStatus.class, 6), r.text(7), r.dateTime(8));
    }

    public List<Appointment> findBetween(LocalDate from, LocalDate to) {
        List<Appointment> result = find(a -> !a.date().isBefore(from) && !a.date().isAfter(to));
        result.sort(Comparator.comparing(Appointment::date).thenComparing(Appointment::startTime));
        return result;
    }

    public List<Appointment> findOnDate(LocalDate date) {
        return findBetween(date, date);
    }

    /** Appointments of one doctor that currently occupy a time slot on the given day. */
    public List<Appointment> findOccupying(String doctorId, LocalDate date) {
        return find(a -> a.doctorId().equals(doctorId) && a.date().equals(date) && a.status().occupiesSlot());
    }

    public List<Appointment> findForPatient(String patientId) {
        List<Appointment> result = find(a -> a.patientId().equals(patientId));
        result.sort(Comparator.comparing(Appointment::date).thenComparing(Appointment::startTime).reversed());
        return result;
    }
}
