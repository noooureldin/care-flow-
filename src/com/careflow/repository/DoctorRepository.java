package com.careflow.repository;

import com.careflow.model.Doctor;
import com.careflow.model.WorkingSchedule;

import java.time.DayOfWeek;
import java.util.EnumSet;
import java.util.Set;

public final class DoctorRepository extends CsvRepository<Doctor> {

    public DoctorRepository() {
        super("doctors", "D-", 1, 2);
    }

    @Override
    protected String[] header() {
        return new String[]{"id", "fullName", "specialty", "departmentId", "days", "start", "end",
                "slotMinutes", "fee", "active"};
    }

    @Override
    protected String[] toRow(Doctor d) {
        WorkingSchedule s = d.schedule();
        StringBuilder days = new StringBuilder();
        for (DayOfWeek day : s.days()) {
            if (days.length() > 0) {
                days.append('|');
            }
            days.append(day.name());
        }
        return Row.of(d.id(), d.fullName(), d.specialty(), d.departmentId(), days, s.start(), s.end(),
                s.slotMinutes(), d.fee(), d.active());
    }

    @Override
    protected Doctor fromRow(Row r) {
        Set<DayOfWeek> days = EnumSet.noneOf(DayOfWeek.class);
        for (String name : r.text(4).split("\\|")) {
            if (!name.isBlank()) {
                days.add(DayOfWeek.valueOf(name.trim()));
            }
        }
        WorkingSchedule schedule = new WorkingSchedule(days, r.time(5), r.time(6), r.integer(7));
        return new Doctor(r.text(0), r.text(1), r.text(2), r.text(3), schedule, r.money(8), r.flag(9));
    }
}
