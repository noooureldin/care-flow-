package com.careflow.repository;

import com.careflow.model.Priority;
import com.careflow.model.QueueEntry;
import com.careflow.model.QueueStatus;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

public final class QueueRepository extends CsvRepository<QueueEntry> {

    public QueueRepository() {
        super("queue", "QE-", 1, 4);
    }

    @Override
    protected String[] header() {
        return new String[]{"id", "appointmentId", "patientId", "doctorId", "token", "priority", "queuedAt",
                "status", "calledAt", "missedCalls"};
    }

    @Override
    protected String[] toRow(QueueEntry e) {
        return Row.of(e.id(), e.appointmentId(), e.patientId(), e.doctorId(), e.token(), e.priority(),
                e.queuedAt(), e.status(), e.calledAt(), e.missedCalls());
    }

    @Override
    protected QueueEntry fromRow(Row r) {
        return new QueueEntry(r.text(0), r.text(1), r.text(2), r.text(3), r.text(4), r.choice(Priority.class, 5),
                r.dateTime(6), r.choice(QueueStatus.class, 7), r.optionalDateTime(8), r.integer(9));
    }

    public List<QueueEntry> findForDay(LocalDate day) {
        return find(e -> e.queuedAt().toLocalDate().equals(day));
    }

    public Optional<QueueEntry> findByAppointment(String appointmentId) {
        return find(e -> e.appointmentId().equals(appointmentId)).stream().findFirst();
    }

    public Optional<QueueEntry> findActiveForDoctor(String doctorId, QueueStatus status) {
        return find(e -> e.doctorId().equals(doctorId) && e.status() == status).stream().findFirst();
    }
}
