package com.careflow.facade;

import com.careflow.dto.DepartmentForm;
import com.careflow.dto.DoctorForm;
import com.careflow.model.Department;
import com.careflow.model.Doctor;
import com.careflow.service.DepartmentService;
import com.careflow.service.DoctorService;
import com.careflow.service.StaffDirectory;
import com.careflow.util.Result;
import java.util.List;

/** The departments and doctors operations: hands each request to the service that owns it. */
final class StaffFacade implements StaffOperations {

    private final DepartmentService departmentService;
    private final DoctorService doctorService;
    private final StaffDirectory staff;

    StaffFacade(DepartmentService departmentService, DoctorService doctorService, StaffDirectory staff) {
        this.departmentService = departmentService;
        this.doctorService = doctorService;
        this.staff = staff;
    }

    @Override
    public Result<List<Department>> departments(boolean includeInactive) {
        return Result.ok(staff.departments(includeInactive));
    }

    @Override
    public Result<List<Doctor>> doctors(String departmentId, boolean includeInactive) {
        return Result.ok(staff.doctors(departmentId, includeInactive));
    }

    @Override
    public Result<Department> addDepartment(DepartmentForm form) {
        return departmentService.add(form);
    }

    @Override
    public Result<Department> updateDepartment(String departmentId, DepartmentForm form) {
        return departmentService.update(departmentId, form);
    }

    @Override
    public Result<Department> setDepartmentActive(String departmentId, boolean active) {
        return departmentService.setActive(departmentId, active);
    }

    @Override
    public Result<Doctor> addDoctor(DoctorForm form) {
        return doctorService.add(form);
    }

    @Override
    public Result<Doctor> updateDoctor(String doctorId, DoctorForm form) {
        return doctorService.update(doctorId, form);
    }

    @Override
    public Result<Doctor> setDoctorActive(String doctorId, boolean active) {
        return doctorService.setActive(doctorId, active);
    }
}
