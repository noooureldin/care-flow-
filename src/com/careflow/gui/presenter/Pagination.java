package com.careflow.gui.presenter;

import java.util.List;

/** Page arithmetic for a list shown a few rows at a time. Holds no Swing, so it can be tested alone. */
public final class Pagination {

    private final int pageSize;
    private int current;
    private int total;

    public Pagination(int pageSize) {
        if (pageSize < 1) {
            throw new IllegalArgumentException("Page size must be at least 1");
        }
        this.pageSize = pageSize;
    }

    /** Moves to the page (0-based) of a list with {@code totalItems} items, clamped to the pages that exist. */
    public void show(int pageIndex, int totalItems) {
        total = Math.max(0, totalItems);
        current = Math.max(0, Math.min(pageIndex, pages() - 1));
    }

    public int pages() {
        return Math.max(1, (total + pageSize - 1) / pageSize);
    }

    public int current() {
        return current;
    }

    public int pageSize() {
        return pageSize;
    }

    public boolean hasPrevious() {
        return current > 0;
    }

    public boolean hasNext() {
        return current < pages() - 1;
    }

    /** First item number on the page, counting from 1; 0 when the list is empty. */
    public int firstShown() {
        return total == 0 ? 0 : current * pageSize + 1;
    }

    public int lastShown() {
        return Math.min(total, (current + 1) * pageSize);
    }

    public boolean exists(int pageIndex) {
        return pageIndex >= 0 && pageIndex < pages();
    }

    public <T> List<T> slice(List<T> items) {
        int from = Math.min(current * pageSize, items.size());
        return items.subList(from, Math.min(items.size(), from + pageSize));
    }
}
