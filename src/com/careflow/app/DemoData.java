package com.careflow.app;

import com.careflow.dto.AppointmentRequest;
import com.careflow.dto.DepartmentForm;
import com.careflow.dto.DoctorForm;
import com.careflow.dto.MedicationForm;
import com.careflow.dto.PatientForm;
import com.careflow.dto.UserForm;
import com.careflow.facade.ServiceRegistry;
import com.careflow.model.Department;
import com.careflow.model.Doctor;
import com.careflow.model.Patient;
import com.careflow.model.Role;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

/**
 * Sample data for a first run. It goes through the same services as the screens,
 * so the data obeys every validation and business rule; nothing is written around them.
 */
final class DemoData {

    static final String DEFAULT_PASSWORD = "careflow1";

    private DemoData() {
    }

    static void seed(ServiceRegistry s, Clock clock) {
        List<Department> departments = new ArrayList<>();
        for (String[] d : new String[][]{
                {"Cardiology", "Heart and blood vessels"},
                {"Pediatrics", "Children and adolescents"},
                {"Orthopedics", "Bones, joints and muscles"},
                {"Dermatology", "Skin, hair and nails"},
                {"General Medicine", "Primary care and check-ups"}}) {
            departments.add(s.departmentService().add(new DepartmentForm(d[0], d[1])).get());
        }

        Set<DayOfWeek> weekdays = EnumSet.of(DayOfWeek.MONDAY, DayOfWeek.TUESDAY, DayOfWeek.WEDNESDAY,
                DayOfWeek.THURSDAY, DayOfWeek.FRIDAY);
        Set<DayOfWeek> allWeek = EnumSet.allOf(DayOfWeek.class);
        List<Doctor> doctors = new ArrayList<>();
        doctors.add(doctor(s, "Ahmed Hassan", "Cardiologist", departments.get(0), weekdays, 9, 17, 30, "400"));
        doctors.add(doctor(s, "Mona Khalil", "Pediatrician", departments.get(1), allWeek, 9, 21, 20, "300"));
        doctors.add(doctor(s, "Omar Farouk", "Orthopedic Surgeon", departments.get(2), weekdays, 10, 18, 30, "450"));
        doctors.add(doctor(s, "Salma Nabil", "Dermatologist", departments.get(3), allWeek, 12, 22, 20, "350"));
        doctors.add(doctor(s, "Youssef Adel", "General Practitioner", departments.get(4), allWeek, 8, 22, 15, "200"));

        user(s, "admin", "System Administrator", Role.ADMIN, null);
        user(s, "reception", "Nour Samir", Role.RECEPTIONIST, null);
        user(s, "pharmacist", "Hala Mostafa", Role.PHARMACIST, null);
        user(s, "accountant", "Tarek Ibrahim", Role.ACCOUNTANT, null);
        user(s, "ahmed.hassan", "Ahmed Hassan", Role.DOCTOR, doctors.get(0).id());
        user(s, "mona.khalil", "Mona Khalil", Role.DOCTOR, doctors.get(1).id());
        user(s, "omar.farouk", "Omar Farouk", Role.DOCTOR, doctors.get(2).id());
        user(s, "salma.nabil", "Salma Nabil", Role.DOCTOR, doctors.get(3).id());
        user(s, "youssef.adel", "Youssef Adel", Role.DOCTOR, doctors.get(4).id());

        for (String[] m : new String[][]{
                {"Paracetamol 500mg", "Analgesic", "240", "50", "12"},
                {"Amoxicillin 500mg", "Antibiotic", "120", "40", "45"},
                {"Ibuprofen 400mg", "Anti-inflammatory", "18", "30", "25"},
                {"Omeprazole 20mg", "Gastro", "90", "30", "38"},
                {"Atorvastatin 20mg", "Cardiology", "60", "25", "85"},
                {"Metformin 850mg", "Diabetes", "0", "30", "30"},
                {"Cetirizine 10mg", "Antihistamine", "150", "30", "18"},
                {"Salbutamol Inhaler", "Respiratory", "35", "15", "60"},
                {"Hydrocortisone Cream", "Dermatology", "45", "15", "42"}}) {
            s.inventory().add(new MedicationForm(m[0], m[1], Integer.valueOf(m[2]), Integer.valueOf(m[3]), new BigDecimal(m[4])));
        }

        LocalDate today = LocalDate.now(clock);
        List<Patient> patients = new ArrayList<>();
        String[][] people = {
                {"Sara Mahmoud", "01012345678", "12 Fouad St, Alexandria", "1988-04-12", "Karim Mahmoud", "01098765432", "Penicillin"},
                {"Karim Aly", "01123456789", "5 Corniche Rd, Alexandria", "1975-09-30", "Dina Aly", "01187654321", ""},
                {"Layla Hassan", "01234567890", "33 Sporting St, Alexandria", "2021-02-08", "Hassan Ibrahim", "01276543210", ""},
                {"Mahmoud Saeed", "01512345670", "8 Gleem Ave, Alexandria", "1952-11-21", "Amal Saeed", "01565432109", "Aspirin"},
                {"Nadia Fawzy", "01011112222", "70 Smouha Blvd, Alexandria", "1996-06-17", "Walid Fawzy", "01033334444", ""},
                {"Hossam Reda", "01155556666", "21 Mandara Rd, Alexandria", "1983-01-05", "Rania Reda", "01177778888", ""},
                {"Rana Youssef", "01299990000", "14 Roushdy St, Alexandria", "1991-12-02", "Youssef Gamal", "01211223344", "Latex"},
                {"Adam Tamer", "01044556677", "9 Stanley Bay, Alexandria", "2018-07-25", "Tamer Adel", "01066778899", ""},
                {"Farida Zaki", "01100998877", "40 Kafr Abdu, Alexandria", "1969-03-14", "Zaki Mansour", "01122334455", ""},
                {"Ibrahim Nasser", "01277665544", "2 El Horreya Rd, Alexandria", "1960-08-09", "Hoda Nasser", "01288990011", "Sulfa drugs"},
                {"Yara Salah", "01533221100", "18 Bahary St, Alexandria", "2003-05-30", "Salah Hamed", "01544332211", ""},
                {"Mostafa Kamel", "01022003344", "27 Louran St, Alexandria", "1979-10-19", "Heba Kamel", "01033445566", ""}};
        for (String[] p : people) {
            patients.add(s.patientRegistration().register(new PatientForm(p[0], p[1], p[2],
                    LocalDate.parse(p[3]), p[4], p[5], p[6])).get());
        }

        // Appointments: a few later today (so the queue can be tried straight away) and some over the coming days.
        LocalDateTime nextHour = LocalDateTime.now(clock).plusHours(1).withMinute(0).withSecond(0).withNano(0);
        LocalDateTime start = nextHour.isBefore(today.atTime(9, 0)) ? today.atTime(9, 0) : nextHour;
        int patientIndex = 0;
        for (int d = 0; d < doctors.size(); d++) {
            for (int k = 0; k < 3; k++) {
                LocalDateTime at = start.plusMinutes(60L * k + 20L * d);
                if (at.toLocalDate().equals(today)) {
                    tryBook(s, patients.get(patientIndex++ % patients.size()), doctors.get(d), today, at.toLocalTime());
                }
            }
        }
        for (int day = 1; day <= 6; day++) {
            for (int d = 0; d < doctors.size(); d++) {
                LocalTime time = LocalTime.of(10 + (day + d) % 5, ((day + d) % 2) * 30);
                tryBook(s, patients.get(patientIndex++ % patients.size()), doctors.get(d), today.plusDays(day), time);
            }
        }
    }

    private static Doctor doctor(ServiceRegistry s, String name, String specialty, Department department,
                                 Set<DayOfWeek> days, int from, int to, int slot, String fee) {
        return s.doctorService().add(new DoctorForm(name, specialty, department.id(), days,
                LocalTime.of(from, 0), LocalTime.of(to, 0), slot, new BigDecimal(fee))).get();
    }

    private static void user(ServiceRegistry s, String username, String fullName, Role role, String doctorId) {
        s.users().create(new UserForm(username, fullName, role, doctorId, DEFAULT_PASSWORD)).get();
    }

    /** Demo bookings that do not fit the doctor's hours (for example late tonight) are simply skipped. */
    private static void tryBook(ServiceRegistry s, Patient patient, Doctor doctor, LocalDate date, LocalTime time) {
        s.booking().book(new AppointmentRequest(patient.id(), doctor.id(), date, time, "Check-up"));
    }
}
