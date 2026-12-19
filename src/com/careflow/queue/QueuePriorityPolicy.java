package com.careflow.queue;

import com.careflow.model.Patient;
import com.careflow.model.Priority;

import java.time.LocalDate;

/** Hospital rule for the default priority: young children and seniors are seen sooner. */
public final class QueuePriorityPolicy {

    private final int childAge;
    private final int seniorAge;

    public QueuePriorityPolicy(int childAge, int seniorAge) {
        this.childAge = childAge;
        this.seniorAge = seniorAge;
    }

    public Priority defaultFor(Patient patient, LocalDate today) {
        int age = patient.ageOn(today);
        return age <= childAge || age >= seniorAge ? Priority.HIGH : Priority.NORMAL;
    }
}
