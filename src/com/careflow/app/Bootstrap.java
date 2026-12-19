package com.careflow.app;

import com.careflow.billing.InvoiceCalculator;
import com.careflow.event.EventBus;
import com.careflow.facade.HospitalFacade;
import com.careflow.facade.HospitalOperations;
import com.careflow.facade.ServiceRegistry;
import com.careflow.queue.QueueOrderingFactory;
import com.careflow.queue.QueuePriorityPolicy;
import com.careflow.repository.ActivityRepository;
import com.careflow.repository.AppointmentRepository;
import com.careflow.repository.ConsultationRepository;
import com.careflow.repository.DataStore;
import com.careflow.repository.IntegrityCheck;
import com.careflow.repository.DepartmentRepository;
import com.careflow.repository.DoctorRepository;
import com.careflow.repository.InvoiceRepository;
import com.careflow.repository.MedicationRepository;
import com.careflow.repository.PatientRepository;
import com.careflow.repository.PrescriptionRepository;
import com.careflow.repository.QueueRepository;
import com.careflow.repository.SettingsRepository;
import com.careflow.repository.StorageBackend;
import com.careflow.repository.UserRepository;
import com.careflow.security.RolePolicy;
import com.careflow.security.Session;
import com.careflow.service.*;
import com.careflow.service.booking.BookingRule;
import com.careflow.service.booking.BookingRules;
import com.careflow.validation.validators.*;

import com.careflow.exception.PersistenceException;
import com.careflow.util.Messages;

import java.time.Clock;
import java.util.List;
import java.util.concurrent.locks.Lock;
import java.util.concurrent.locks.ReentrantLock;
import java.util.function.Supplier;

/**
 * The composition root: the only place that knows every concrete class.
 * Everything else receives its collaborators through constructors (Dependency Inversion),
 * which is also what lets the tests build the same system on an in-memory or failing storage.
 */
public final class Bootstrap {

    private Bootstrap() {
    }

    public static Application build(StorageBackend backend, Clock clock) {
        DataStore store = new DataStore(backend);
        PatientRepository patients = store.register(new PatientRepository());
        DepartmentRepository departments = store.register(new DepartmentRepository());
        DoctorRepository doctors = store.register(new DoctorRepository());
        UserRepository users = store.register(new UserRepository());
        AppointmentRepository appointments = store.register(new AppointmentRepository());
        QueueRepository queue = store.register(new QueueRepository());
        ConsultationRepository consultations = store.register(new ConsultationRepository());
        MedicationRepository medications = store.register(new MedicationRepository());
        PrescriptionRepository prescriptions = store.register(new PrescriptionRepository());
        InvoiceRepository invoices = store.register(new InvoiceRepository());
        ActivityRepository activity = store.register(new ActivityRepository());
        SettingsRepository settingsTable = store.register(new SettingsRepository());
        List<String> warnings = store.loadAll();
        warnings.addAll(new IntegrityCheck(patients, departments, doctors, appointments, queue, consultations,
                prescriptions, invoices).dropOrphans());

        EventBus bus = new EventBus();
        UnitOfWork work = new UnitOfWork(store, bus);
        ActivityLog log = new ActivityLog(activity, clock);
        SettingsService settings = new SettingsService(settingsTable, work, log);

        Supplier<String> currency = () -> settings.text(SettingsService.CURRENCY);
        InvoiceCalculator calculator = new InvoiceCalculator();
        ViewAssembler views = new ViewAssembler(patients, doctors, departments, calculator);

        PasswordHasher hasher = new PasswordHasher();
        AuthService auth = new AuthService(users, hasher, new LoginValidator());
        UserService userService = new UserService(users, doctors, new UserAccountFactory(hasher),
                new UserValidator(true), new UserValidator(false), work, log);

        PatientRegistrationService registration = new PatientRegistrationService(
                patients, appointments, new PatientValidator(clock), work, log, clock);
        PatientSearchService search = new PatientSearchService(patients);
        PatientHistoryService history = new PatientHistoryService(
                patients, appointments, consultations, prescriptions, invoices, views);

        DepartmentService departmentService = new DepartmentService(
                departments, doctors, new DepartmentValidator(), work, log);
        DoctorService doctorService = new DoctorService(
                doctors, departments, appointments, new DoctorValidator(), work, log, clock);
        StaffDirectory staff = new StaffDirectory(departments, doctors);

        BookingRule bookingRules = BookingRules.standard(patients, doctors, appointments, clock,
                () -> settings.number(SettingsService.BOOKING_HORIZON_DAYS));
        SlotService slots = new SlotService(doctors, appointments, views, clock);
        BookingService booking = new BookingService(appointments, doctors, bookingRules,
                new AppointmentRequestValidator(), views, work, log, clock);
        AppointmentLifecycleService lifecycle = new AppointmentLifecycleService(
                appointments, queue, bookingRules, views, work, log);
        ScheduleService schedule = new ScheduleService(appointments, views);

        Supplier<QueuePriorityPolicy> priorityPolicy = () -> new QueuePriorityPolicy(
                settings.number(SettingsService.CHILD_AGE), settings.number(SettingsService.SENIOR_AGE));
        Supplier<com.careflow.queue.QueueOrdering> ordering = () -> QueueOrderingFactory.create(
                settings.text(SettingsService.QUEUE_ORDERING), settings.number(SettingsService.QUEUE_AGING_MINUTES));
        CheckInService checkIn = new CheckInService(appointments, patients, queue, new TokenGenerator(queue),
                priorityPolicy, views, work, log, clock);
        QueueCallService queueCall = new QueueCallService(queue, appointments, doctors, ordering,
                () -> settings.number(SettingsService.QUEUE_MAX_MISSED_CALLS), views, work, log, clock);
        QueueQueryService queueQuery = new QueueQueryService(queue, ordering, views, clock);

        InvoiceService invoiceService = new InvoiceService(invoices, calculator, new ServiceChargeValidator(),
                new DiscountValidator(), views, work, log, clock, currency);
        PaymentService payments = new PaymentService(invoices, calculator, new PaymentAmountValidator(),
                views, work, log, clock, currency);
        BillingQueryService billingQuery = new BillingQueryService(invoices, calculator, views);

        ConsultationService consultation = new ConsultationService(consultations, appointments, queue, doctors,
                invoiceService, new ConsultationFormValidator(new VitalsValidator()), views, work, log, clock);
        ConsultationTestService tests = new ConsultationTestService(
                consultations, new TestRequestValidator(), views, work, log);
        PrescribingService prescribing = new PrescribingService(consultations, prescriptions, medications,
                new PrescriptionLineValidator(), views, work, log, clock);
        ConsultationQueryService consultationQuery = new ConsultationQueryService(
                consultations, patients, prescriptions, views, clock);

        InventoryService inventory = new InventoryService(medications, new MedicationValidator(),
                new QuantityValidator("Quantity", 100_000), work, log);
        PharmacyQueryService pharmacyQuery = new PharmacyQueryService(prescriptions, consultations, medications, views);
        DispensingService dispensing = new DispensingService(prescriptions, consultations, medications,
                invoiceService, new TextValidator("Reason", true, 200), views, work, log);

        DashboardService dashboard = new DashboardService(patients, appointments, invoices, medications,
                activity, queueQuery, views, clock);
        ReportService reports = new ReportService(appointments, invoices, calculator, views);

        ServiceRegistry registry = new ServiceRegistry(auth, userService, settings, registration, search, history,
                departmentService, doctorService, staff, slots, booking, lifecycle, schedule, checkIn, queueCall,
                queueQuery, consultation, tests, prescribing, consultationQuery, inventory, pharmacyQuery,
                dispensing, invoiceService, payments, billingQuery, dashboard, reports, new ReportCsvExporter());

        Lock oneAtATime = new ReentrantLock();
        Session session = new Session();
        RolePolicy policy = new RolePolicy();
        HospitalOperations facade = HospitalFacade.create(registry, session, policy, oneAtATime);

        if (users.count() == 0) {
            if (patients.count() + departments.count() + doctors.count() > 0) {
                throw new PersistenceException(Messages.get("bootstrap.accounts-missing"));
            }
            DemoData.seed(registry, clock);
        }
        return new Application(facade, bus, warnings,
                () -> HospitalFacade.create(registry, new Session(), policy, oneAtATime));
    }
}
