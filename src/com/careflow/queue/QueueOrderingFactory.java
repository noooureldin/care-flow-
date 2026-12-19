package com.careflow.queue;

/**
 * Factory: turns the configured name into a ready strategy object, so the
 * rest of the system never contains {@code new PriorityOrdering()} or a
 * switch on the setting.
 */
public final class QueueOrderingFactory {

    private QueueOrderingFactory() {
    }

    public static QueueOrdering create(String name, int agingMinutes) {
        return switch (name) {
            case "FIFO" -> new ArrivalOrdering();
            case "PRIORITY" -> new PriorityOrdering();
            default -> new PriorityWithAgingOrdering(agingMinutes);
        };
    }
}
