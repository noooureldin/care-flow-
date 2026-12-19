package com.careflow.model;

import java.time.LocalDateTime;

public record ActivityEntry(String id, LocalDateTime at, ActivityKind kind, String message) implements Identifiable {
}
