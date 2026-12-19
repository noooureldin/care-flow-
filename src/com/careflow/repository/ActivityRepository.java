package com.careflow.repository;

import com.careflow.model.ActivityEntry;
import com.careflow.model.ActivityKind;

import java.util.Comparator;
import java.util.List;

public final class ActivityRepository extends CsvRepository<ActivityEntry> {

    private static final int KEEP_LATEST = 500;

    public ActivityRepository() {
        super("activity", "ACT-", 1, 5);
    }

    @Override
    protected String[] header() {
        return new String[]{"id", "at", "kind", "message"};
    }

    @Override
    protected String[] toRow(ActivityEntry e) {
        return Row.of(e.id(), e.at(), e.kind(), e.message());
    }

    @Override
    protected ActivityEntry fromRow(Row r) {
        return new ActivityEntry(r.text(0), r.dateTime(1), r.choice(ActivityKind.class, 2), r.text(3));
    }

    public List<ActivityEntry> latest(int limit) {
        List<ActivityEntry> all = findAll();
        all.sort(Comparator.comparing(ActivityEntry::at).reversed().thenComparing(ActivityEntry::id, Comparator.reverseOrder()));
        return all.size() > limit ? new java.util.ArrayList<>(all.subList(0, limit)) : all;
    }

    /** Keeps the feed from growing forever: only the newest entries are retained. */
    public void trim() {
        List<ActivityEntry> newestFirst = latest(Integer.MAX_VALUE);
        for (int i = KEEP_LATEST; i < newestFirst.size(); i++) {
            remove(newestFirst.get(i).id());
        }
    }
}
