package com.careflow.model;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * An invoice is plain data: items, discounts and payments. Totals and the
 * paid/unpaid state are derived by {@code InvoiceCalculator}, so they can
 * never drift out of sync with the items and payments.
 */
public record Invoice(
        String id,
        String patientId,
        String appointmentId,
        LocalDateTime createdAt,
        List<InvoiceItem> items,
        List<Discount> discounts,
        List<Payment> payments) implements Identifiable {

    public Invoice {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(patientId, "patientId");
        Objects.requireNonNull(createdAt, "createdAt");
        appointmentId = appointmentId == null ? "" : appointmentId;
        items = List.copyOf(items);
        discounts = List.copyOf(discounts);
        payments = List.copyOf(payments);
    }

    public Invoice withItem(InvoiceItem item) {
        List<InvoiceItem> updated = new ArrayList<>(items);
        updated.add(item);
        return new Invoice(id, patientId, appointmentId, createdAt, updated, discounts, payments);
    }

    public Invoice withDiscount(Discount discount) {
        List<Discount> updated = new ArrayList<>(discounts);
        updated.add(discount);
        return new Invoice(id, patientId, appointmentId, createdAt, items, updated, payments);
    }

    public Invoice withPayment(Payment payment) {
        List<Payment> updated = new ArrayList<>(payments);
        updated.add(payment);
        return new Invoice(id, patientId, appointmentId, createdAt, items, discounts, updated);
    }
}
