package com.careflow.service;

import com.careflow.util.Messages;
import com.careflow.billing.InvoiceCalculator;
import com.careflow.billing.InvoiceTotals;
import com.careflow.dto.InvoiceView;
import com.careflow.event.EventType;
import com.careflow.model.ActivityKind;
import com.careflow.model.Invoice;
import com.careflow.model.Payment;
import com.careflow.model.PaymentMethod;
import com.careflow.repository.InvoiceRepository;
import com.careflow.util.Money;
import com.careflow.util.Result;
import com.careflow.validation.ValidationResult;
import com.careflow.validation.Validator;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.LocalDateTime;
import java.util.function.Supplier;

/** Records full or partial payments and keeps the balance correct. */
public final class PaymentService {

    private final InvoiceRepository invoices;
    private final InvoiceCalculator calculator;
    private final Validator<BigDecimal> amountValidator;
    private final ViewAssembler views;
    private final UnitOfWork work;
    private final ActivityLog log;
    private final Clock clock;
    private final Supplier<String> currency;

    public PaymentService(InvoiceRepository invoices, InvoiceCalculator calculator, Validator<BigDecimal> amountValidator,
                          ViewAssembler views, UnitOfWork work, ActivityLog log, Clock clock, Supplier<String> currency) {
        this.invoices = invoices;
        this.calculator = calculator;
        this.amountValidator = amountValidator;
        this.views = views;
        this.work = work;
        this.log = log;
        this.clock = clock;
        this.currency = currency;
    }

    public Result<InvoiceView> record(String invoiceId, BigDecimal amount, PaymentMethod method, String receivedBy) {
        ValidationResult check = amountValidator.validate(amount);
        if (!check.isValid()) {
            return check.toFailure();
        }
        if (method == null) {
            return Result.fail(Messages.get("payment-service.choose-a-payment-method"));
        }
        return work.run(() -> invoices.require(invoiceId, "invoice").flatMap(invoice -> {
            InvoiceTotals totals = calculator.totalsOf(invoice);
            if (totals.remaining().signum() == 0) {
                return Result.fail(Messages.get("payment-service.this-invoice-is-already-fully"));
            }
            BigDecimal paying = Money.scale(amount);
            if (paying.compareTo(totals.remaining()) > 0) {
                return Result.fail(Messages.get("payment-service.the-payment-of-is-more", Money.format(paying, currency.get()), Money.format(totals.remaining(), currency.get())));
            }
            Invoice updated = invoice.withPayment(new Payment(paying, method, LocalDateTime.now(clock), receivedBy));
            invoices.save(updated);
            log.record(ActivityKind.BILLING, "Payment received: " + Money.format(paying, currency.get())
                    + " for " + invoiceId + " (" + views.patientName(invoice.patientId()) + ")");
            return Result.ok(views.invoice(updated));
        }), EventType.BILLING);
    }
}
