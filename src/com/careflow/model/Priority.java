package com.careflow.model;

public enum Priority {
    NORMAL("Normal", 1),
    HIGH("High", 2),
    URGENT("Urgent", 3);

    private final String label;
    private final int rank;

    Priority(String label, int rank) {
        this.label = label;
        this.rank = rank;
    }

    public String label() {
        return label;
    }

    public int rank() {
        return rank;
    }
}
