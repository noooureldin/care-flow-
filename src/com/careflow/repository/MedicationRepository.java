package com.careflow.repository;

import com.careflow.model.Medication;

import java.util.Optional;

public final class MedicationRepository extends CsvRepository<Medication> {

    public MedicationRepository() {
        super("medications", "M-", 1, 3);
    }

    @Override
    protected String[] header() {
        return new String[]{"id", "name", "category", "stock", "reorderLevel", "unitPrice"};
    }

    @Override
    protected String[] toRow(Medication m) {
        return Row.of(m.id(), m.name(), m.category(), m.stock(), m.reorderLevel(), m.unitPrice());
    }

    @Override
    protected Medication fromRow(Row r) {
        return new Medication(r.text(0), r.text(1), r.text(2), r.integer(3), r.integer(4), r.money(5));
    }

    public Optional<Medication> findByName(String name, String exceptId) {
        return find(m -> !m.id().equals(exceptId) && m.name().equalsIgnoreCase(name.trim())).stream().findFirst();
    }
}
