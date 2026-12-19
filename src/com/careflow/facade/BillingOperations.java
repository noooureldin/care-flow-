package com.careflow.facade;

import com.careflow.dto.DiscountForm;
import com.careflow.dto.InvoiceView;
import com.careflow.dto.ServiceChargeForm;
import com.careflow.model.InvoiceStatus;
import com.careflow.model.PaymentMethod;
import com.careflow.security.Permission;
import com.careflow.security.Requires;
import com.careflow.util.Result;
import java.math.BigDecimal;
import java.util.List;

/** Invoices, charges, discounts and payments. */
public interface BillingOperations {

    @Requires(Permission.BILLING_VIEW)
    Result<List<InvoiceView>> invoices(InvoiceStatus status, String query);

    @Requires(Permission.BILLING_VIEW)
    Result<InvoiceView> invoice(String invoiceId);

    @Requires(Permission.BILLING_MANAGE)
    Result<InvoiceView> addServiceCharge(String invoiceId, ServiceChargeForm form);

    @Requires(Permission.BILLING_MANAGE)
    Result<InvoiceView> applyDiscount(String invoiceId, DiscountForm form);

    @Requires(Permission.BILLING_MANAGE)
    Result<InvoiceView> recordPayment(String invoiceId, BigDecimal amount, PaymentMethod method);
}
