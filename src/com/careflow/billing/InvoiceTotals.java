package com.careflow.billing;

import com.careflow.model.InvoiceStatus;

import java.math.BigDecimal;

public record InvoiceTotals(
        BigDecimal subtotal,
        BigDecimal discount,
        BigDecimal total,
        BigDecimal paid,
        BigDecimal remaining,
        InvoiceStatus status) {
}
