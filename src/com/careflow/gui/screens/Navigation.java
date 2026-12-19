package com.careflow.gui.screens;

import com.careflow.app.Application;
import com.careflow.gui.components.Icons;
import com.careflow.gui.support.Screen;
import com.careflow.security.Permission;

import java.util.List;
import java.util.function.Function;

/** The sidebar entries in display order. A role sees only the entries whose permission it holds. */
final class Navigation {

    record Item(String label, String title, Icons.Name icon, Permission permission, Function<Application, Screen> factory) {
    }

    private Navigation() {
    }

    static List<Item> items() {
        return List.of(
                new Item("Overview", "Dashboard", Icons.Name.HOME, Permission.DASHBOARD_VIEW, DashboardScreen::new),
                new Item("Patients", "Patients", Icons.Name.PERSON, Permission.PATIENT_VIEW, PatientsScreen::new),
                new Item("Doctors & Departments", "Doctors & Departments", Icons.Name.PEOPLE, Permission.STAFF_VIEW, StaffScreen::new),
                new Item("Appointments", "Appointments", Icons.Name.CALENDAR, Permission.APPOINTMENT_VIEW, AppointmentsScreen::new),
                new Item("Patient Queue", "Patient Queue", Icons.Name.LIST, Permission.QUEUE_VIEW, QueueScreen::new),
                new Item("Consultation", "Consultation", Icons.Name.PLUS, Permission.CONSULTATION_VIEW, ConsultationScreen::new),
                new Item("Pharmacy", "Pharmacy", Icons.Name.PILL, Permission.PHARMACY_VIEW, PharmacyScreen::new),
                new Item("Billing", "Billing", Icons.Name.DOLLAR, Permission.BILLING_VIEW, BillingScreen::new),
                new Item("Reports", "Reports", Icons.Name.CHART, Permission.REPORTS_VIEW, ReportsScreen::new),
                new Item("Administration", "Administration", Icons.Name.SHIELD, Permission.USERS_MANAGE, AdminScreen::new));
    }
}
