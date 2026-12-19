package com.careflow.dto;

import com.careflow.billing.InvoiceTotals;
import com.careflow.model.Invoice;

public record InvoiceView(Invoice invoice, String patientName, InvoiceTotals totals) {
}
