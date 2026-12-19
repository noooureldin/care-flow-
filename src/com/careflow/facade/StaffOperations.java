package com.careflow.facade;

import com.careflow.dto.DepartmentForm;
import com.careflow.dto.DoctorForm;
import com.careflow.model.Department;
import com.careflow.model.Doctor;
import com.careflow.security.Permission;
import com.careflow.security.Requires;
import com.careflow.util.Result;
import java.util.List;

/** Departments and doctors. */
public interface StaffOperations {

    @Requires(Permission.STAFF_VIEW)
    Result<List<Department>> departments(boolean includeInactive);

    @Requires(Permission.STAFF_VIEW)
    Result<List<Doctor>> doctors(String departmentId, boolean includeInactive);

    @Requires(Permission.STAFF_MANAGE)
    Result<Department> addDepartment(DepartmentForm form);

    @Requires(Permission.STAFF_MANAGE)
    Result<Department> updateDepartment(String departmentId, DepartmentForm form);

    @Requires(Permission.STAFF_MANAGE)
    Result<Department> setDepartmentActive(String departmentId, boolean active);

    @Requires(Permission.STAFF_MANAGE)
    Result<Doctor> addDoctor(DoctorForm form);

    @Requires(Permission.STAFF_MANAGE)
    Result<Doctor> updateDoctor(String doctorId, DoctorForm form);

    @Requires(Permission.STAFF_MANAGE)
    Result<Doctor> setDoctorActive(String doctorId, boolean active);
}
