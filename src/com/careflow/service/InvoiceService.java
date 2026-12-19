package com.careflow.service;

import com.careflow.util.Messages;
import com.careflow.billing.InvoiceBuilder;
import com.careflow.billing.InvoiceCalculator;
import com.careflow.billing.InvoiceTotals;
import com.careflow.dto.DiscountForm;
import com.careflow.dto.InvoiceView;
import com.careflow.dto.ServiceChargeForm;
import com.careflow.event.EventType;
import com.careflow.model.ActivityKind;
import com.careflow.model.Consultation;
import com.careflow.model.Discount;
import com.careflow.model.DiscountType;
import com.careflow.model.Doctor;
import com.careflow.model.Invoice;
import com.careflow.model.InvoiceItem;
import com.careflow.model.ItemType;
import com.careflow.model.TestRequest;
import com.careflow.repository.InvoiceRepository;
import com.careflow.util.DisplayNames;
import com.careflow.util.Money;
import com.careflow.util.Result;
import com.careflow.validation.ValidationResult;
import com.careflow.validation.Validator;

import java.time.Clock;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Supplier;

/**
 * Creates invoices and changes their content (extra services, discounts).
 * Payments are handled by {@link PaymentService}; amounts are computed only by {@link InvoiceCalculator}.
 */
public final class InvoiceService {

    private final InvoiceRepository invoices;
    private final InvoiceCalculator calculator;
    private final Validator<ServiceChargeForm> chargeValidator;
    private final Validator<DiscountForm> discountValidator;
    private final ViewAssembler views;
    private final UnitOfWork work;
    private final ActivityLog log;
    private final Clock clock;
    private final Supplier<String> currency;

    public InvoiceService(InvoiceRepository invoices, InvoiceCalculator calculator,
                          Validator<ServiceChargeForm> chargeValidator, Validator<DiscountForm> discountValidator,
                          ViewAssembler views, UnitOfWork work, ActivityLog log, Clock clock, Supplier<String> currency) {
        this.invoices = invoices;
        this.calculator = calculator;
        this.chargeValidator = chargeValidator;
        this.discountValidator = discountValidator;
        this.views = views;
        this.work = work;
        this.log = log;
        this.clock = clock;
        this.currency = currency;
    }

    // ---- used inside other services' units of work (no own transaction) ----

    /** Invoice for a finished visit: consultation fee plus every requested test. Reuses an existing invoice. */
    public Invoice createForVisit(Consultation consultation, Doctor doctor) {
        Optional<Invoice> existing = invoices.findByAppointment(consultation.appointmentId());
        if (existing.isPresent()) {
            return existing.get();
        }
        LocalDateTime now = LocalDateTime.now(clock);
        InvoiceBuilder builder = new InvoiceBuilder(invoices.nextIdForYear(now.getYear()), consultation.patientId(), now)
                .forAppointment(consultation.appointmentId())
                .consultationFee(DisplayNames.doctor(doctor.fullName()), doctor.fee());
        for (TestRequest test : consultation.tests()) {
            builder.test(test.name(), test.price());
        }
        Invoice invoice = builder.build();
        invoices.save(invoice);
        log.record(ActivityKind.BILLING, "Invoice " + invoice.id() + " created for " + views.patientName(invoice.patientId()));
        return invoice;
    }

    /** Adds dispensed medication to the visit's invoice (creating one if the visit has none). */
    public Invoice addMedicationCharges(String appointmentId, String patientId, List<InvoiceItem> items) {
        Invoice invoice = invoices.findByAppointment(appointmentId).orElse(null);
        if (invoice == null) {
            LocalDateTime now = LocalDateTime.now(clock);
            InvoiceBuilder builder = new InvoiceBuilder(invoices.nextIdForYear(now.getYear()), patientId, now)
                    .forAppointment(appointmentId);
            items.forEach(i -> builder.item(i.type(), i.description(), i.quantity(), i.unitPrice()));
            invoice = builder.build();
        } else {
            for (InvoiceItem item : items) {
                invoice = invoice.withItem(item);
            }
        }
        invoices.save(invoice);
        return invoice;
    }

    // ---- commands from the billing screen ----

    public Result<InvoiceView> addService(String invoiceId, ServiceChargeForm form) {
        ValidationResult check = chargeValidator.validate(form);
        if (!check.isValid()) {
            return check.toFailure();
        }
        return work.run(() -> invoices.require(invoiceId, "invoice").flatMap(invoice -> {
            Invoice updated = invoice.withItem(new InvoiceItem(ItemType.SERVICE, DisplayNames.clean(form.description()),
                    form.quantity(), Money.scale(form.unitPrice())));
            invoices.save(updated);
            log.record(ActivityKind.BILLING, "Service added to " + invoiceId + ": " + DisplayNames.clean(form.description()));
            return Result.ok(views.invoice(updated));
        }), EventType.BILLING);
    }

    public Result<InvoiceView> applyDiscount(String invoiceId, DiscountForm form) {
        ValidationResult check = discountValidator.validate(form);
        if (!check.isValid()) {
            return check.toFailure();
        }
        return work.run(() -> invoices.require(invoiceId, "invoice").flatMap(invoice -> {
            InvoiceTotals before = calculator.totalsOf(invoice);
            if (form.type() == DiscountType.FIXED && form.value().compareTo(before.total()) > 0) {
                return Result.fail(Messages.get("invoice-service.a-discount-of-is-more", Money.format(form.value(), currency.get()), Money.format(before.total(), currency.get())));
            }
            Discount discount = new Discount(form.type(), Money.scale(form.value()), DisplayNames.clean(form.reason()));
            List<Discount> proposed = new ArrayList<>(invoice.discounts());
            proposed.add(discount);
            InvoiceTotals after = calculator.totalsOf(invoice, proposed);
            if (after.total().compareTo(before.paid()) < 0) {
                return Result.fail(Messages.get("invoice-service.this-discount-would-make-the", Money.format(before.paid(), currency.get())));
            }
            Invoice updated = invoice.withDiscount(discount);
            invoices.save(updated);
            log.record(ActivityKind.BILLING, "Discount applied to " + invoiceId);
            return Result.ok(views.invoice(updated));
        }), EventType.BILLING);
    }
}
