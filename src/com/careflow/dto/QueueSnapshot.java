package com.careflow.dto;

import java.util.List;

public record QueueSnapshot(List<QueueView> entries, int waiting, int called, int inConsultation, long averageWaitMinutes) {
}
