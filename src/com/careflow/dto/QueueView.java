package com.careflow.dto;

import com.careflow.model.QueueEntry;

/** {@code position} is 1 for the next waiting patient of that doctor, 0 when not waiting. */
public record QueueView(QueueEntry entry, String patientName, String doctorName, int position, long waitMinutes) {
}
