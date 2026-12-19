package com.careflow.service;

import com.careflow.billing.InvoiceCalculator;
import com.careflow.dto.AppointmentView;
import com.careflow.dto.InvoiceView;
import com.careflow.model.Appointment;
import com.careflow.model.Department;
import com.careflow.model.Invoice;
import com.careflow.repository.DepartmentRepository;
import com.careflow.repository.DoctorRepository;
import com.careflow.repository.PatientRepository;
import com.careflow.util.DisplayNames;

import java.util.ArrayList;
import java.util.List;

/** Turns stored entities into the display-ready views the screens need (names instead of ids). */
public final class ViewAssembler {

    private final PatientRepository patients;
    private final DoctorRepository doctors;
    private final DepartmentRepository departments;
    private final InvoiceCalculator calculator;

    public ViewAssembler(PatientRepository patients, DoctorRepository doctors,
                         DepartmentRepository departments, InvoiceCalculator calculator) {
        this.patients = patients;
        this.doctors = doctors;
        this.departments = departments;
        this.calculator = calculator;
    }

    public String patientName(String patientId) {
        return patients.findById(patientId).map(p -> p.fullName()).orElse("Unknown patient");
    }

    public String doctorName(String doctorId) {
        return doctors.findById(doctorId).map(d -> DisplayNames.doctor(d.fullName())).orElse("Unknown doctor");
    }

    public String departmentName(String doctorId) {
        return doctors.findById(doctorId)
                .flatMap(d -> departments.findById(d.departmentId()))
                .map(Department::name)
                .orElse("-");
    }

    public AppointmentView appointment(Appointment a) {
        return new AppointmentView(a, patientName(a.patientId()), doctorName(a.doctorId()), departmentName(a.doctorId()));
    }

    public List<AppointmentView> appointments(List<Appointment> list) {
        List<AppointmentView> views = new ArrayList<>();
        for (Appointment a : list) {
            views.add(appointment(a));
        }
        return views;
    }

    public InvoiceView invoice(Invoice invoice) {
        return new InvoiceView(invoice, patientName(invoice.patientId()), calculator.totalsOf(invoice));
    }
}
