package com.careflow.service;

import com.careflow.model.Department;
import com.careflow.model.Doctor;
import com.careflow.repository.DepartmentRepository;
import com.careflow.repository.DoctorRepository;

import java.util.Comparator;
import java.util.List;
import java.util.Optional;

/** Read-only lists of departments and doctors. */
public final class StaffDirectory {

    private final DepartmentRepository departments;
    private final DoctorRepository doctors;

    public StaffDirectory(DepartmentRepository departments, DoctorRepository doctors) {
        this.departments = departments;
        this.doctors = doctors;
    }

    public List<Department> departments(boolean includeInactive) {
        List<Department> list = departments.find(d -> includeInactive || d.active());
        list.sort(Comparator.comparing(Department::name));
        return list;
    }

    /** @param departmentId restrict to one department, or null for all */
    public List<Doctor> doctors(String departmentId, boolean includeInactive) {
        List<Doctor> list = doctors.find(d -> (includeInactive || d.active())
                && (departmentId == null || d.departmentId().equals(departmentId)));
        list.sort(Comparator.comparing(Doctor::fullName));
        return list;
    }

    public Optional<Doctor> doctor(String doctorId) {
        return doctors.findById(doctorId);
    }

    public Optional<Department> department(String departmentId) {
        return departments.findById(departmentId);
    }
}
