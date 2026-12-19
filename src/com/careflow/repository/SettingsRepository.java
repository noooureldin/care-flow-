package com.careflow.repository;

import com.careflow.model.SettingEntry;

public final class SettingsRepository extends CsvRepository<SettingEntry> {

    public SettingsRepository() {
        super("settings", "", 1, 1);
    }

    @Override
    protected String[] header() {
        return new String[]{"key", "value"};
    }

    @Override
    protected String[] toRow(SettingEntry e) {
        return Row.of(e.id(), e.value());
    }

    @Override
    protected SettingEntry fromRow(Row r) {
        return new SettingEntry(r.text(0), r.text(1));
    }
}
