package com.careflow.facade;

import com.careflow.service.AppointmentLifecycleService;
import com.careflow.service.AuthService;
import com.careflow.service.BillingQueryService;
import com.careflow.service.BookingService;
import com.careflow.service.CheckInService;
import com.careflow.service.ConsultationQueryService;
import com.careflow.service.ConsultationService;
import com.careflow.service.ConsultationTestService;
import com.careflow.service.DashboardService;
import com.careflow.service.DepartmentService;
import com.careflow.service.DispensingService;
import com.careflow.service.DoctorService;
import com.careflow.service.InventoryService;
import com.careflow.service.InvoiceService;
import com.careflow.service.PatientHistoryService;
import com.careflow.service.PatientRegistrationService;
import com.careflow.service.PatientSearchService;
import com.careflow.service.PaymentService;
import com.careflow.service.PharmacyQueryService;
import com.careflow.service.PrescribingService;
import com.careflow.service.QueueCallService;
import com.careflow.service.QueueQueryService;
import com.careflow.service.ReportCsvExporter;
import com.careflow.service.ReportService;
import com.careflow.service.ScheduleService;
import com.careflow.service.SettingsService;
import com.careflow.service.SlotService;
import com.careflow.service.StaffDirectory;
import com.careflow.service.UserService;

/** All services in one value, so the facade receives them as a single dependency. */
public record ServiceRegistry(
        AuthService auth,
        UserService users,
        SettingsService settings,
        PatientRegistrationService patientRegistration,
        PatientSearchService patientSearch,
        PatientHistoryService patientHistory,
        DepartmentService departmentService,
        DoctorService doctorService,
        StaffDirectory staff,
        SlotService slots,
        BookingService booking,
        AppointmentLifecycleService lifecycle,
        ScheduleService schedule,
        CheckInService checkIn,
        QueueCallService queueCall,
        QueueQueryService queueQuery,
        ConsultationService consultation,
        ConsultationTestService tests,
        PrescribingService prescribing,
        ConsultationQueryService consultationQuery,
        InventoryService inventory,
        PharmacyQueryService pharmacyQuery,
        DispensingService dispensing,
        InvoiceService invoices,
        PaymentService payments,
        BillingQueryService billingQuery,
        DashboardService dashboard,
        ReportService reports,
        ReportCsvExporter exporter) {
}
