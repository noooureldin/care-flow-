package com.careflow.repository;

import com.careflow.model.Department;

import java.util.Optional;

public final class DepartmentRepository extends CsvRepository<Department> {

    public DepartmentRepository() {
        super("departments", "DEP-", 1, 2);
    }

    @Override
    protected String[] header() {
        return new String[]{"id", "name", "description", "active"};
    }

    @Override
    protected String[] toRow(Department d) {
        return Row.of(d.id(), d.name(), d.description(), d.active());
    }

    @Override
    protected Department fromRow(Row r) {
        return new Department(r.text(0), r.text(1), r.text(2), r.flag(3));
    }

    public Optional<Department> findByName(String name, String exceptId) {
        return find(d -> !d.id().equals(exceptId) && d.name().equalsIgnoreCase(name.trim())).stream().findFirst();
    }
}
