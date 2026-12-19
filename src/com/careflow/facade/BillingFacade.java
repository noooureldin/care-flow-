package com.careflow.facade;

import com.careflow.util.Messages;
import com.careflow.dto.DiscountForm;
import com.careflow.dto.InvoiceView;
import com.careflow.dto.ServiceChargeForm;
import com.careflow.model.InvoiceStatus;
import com.careflow.model.PaymentMethod;
import com.careflow.model.User;
import com.careflow.security.Session;
import com.careflow.service.BillingQueryService;
import com.careflow.service.InvoiceService;
import com.careflow.service.PaymentService;
import com.careflow.util.Result;
import java.math.BigDecimal;
import java.util.List;

/** The billing operations: hands each request to the service that owns it. */
final class BillingFacade implements BillingOperations {

    private final BillingQueryService billingQuery;
    private final InvoiceService invoices;
    private final PaymentService payments;
    private final Session session;

    BillingFacade(BillingQueryService billingQuery, InvoiceService invoices, PaymentService payments, Session session) {
        this.billingQuery = billingQuery;
        this.invoices = invoices;
        this.payments = payments;
        this.session = session;
    }

    @Override
    public Result<List<InvoiceView>> invoices(InvoiceStatus status, String query) {
        return Result.ok(billingQuery.list(status, query));
    }

    @Override
    public Result<InvoiceView> invoice(String invoiceId) {
        return billingQuery.find(invoiceId)
                .map(Result::ok)
                .orElseGet(() -> Result.fail(Messages.get("billing-facade.the-invoice-does-not-exist")));
    }

    @Override
    public Result<InvoiceView> addServiceCharge(String invoiceId, ServiceChargeForm form) {
        return invoices.addService(invoiceId, form);
    }

    @Override
    public Result<InvoiceView> applyDiscount(String invoiceId, DiscountForm form) {
        return invoices.applyDiscount(invoiceId, form);
    }

    @Override
    public Result<InvoiceView> recordPayment(String invoiceId, BigDecimal amount, PaymentMethod method) {
        String cashier = session.user().map(User::fullName).orElse("unknown");
        return payments.record(invoiceId, amount, method, cashier);
    }
}
