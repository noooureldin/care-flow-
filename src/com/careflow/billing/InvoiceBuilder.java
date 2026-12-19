package com.careflow.billing;

import com.careflow.model.Discount;
import com.careflow.model.DiscountType;
import com.careflow.model.Invoice;
import com.careflow.model.InvoiceItem;
import com.careflow.model.ItemType;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Builder pattern: an invoice has several optional parts (items of different
 * kinds, discounts). The builder collects them step by step with readable
 * calls and refuses to produce an invalid invoice (no items, bad quantities).
 */
public final class InvoiceBuilder {

    private final String id;
    private final String patientId;
    private final LocalDateTime createdAt;
    private String appointmentId = "";
    private final List<InvoiceItem> items = new ArrayList<>();
    private final List<Discount> discounts = new ArrayList<>();

    public InvoiceBuilder(String id, String patientId, LocalDateTime createdAt) {
        this.id = id;
        this.patientId = patientId;
        this.createdAt = createdAt;
    }

    public InvoiceBuilder forAppointment(String appointmentId) {
        this.appointmentId = appointmentId;
        return this;
    }

    public InvoiceBuilder consultationFee(String doctorName, BigDecimal fee) {
        return item(ItemType.CONSULTATION, "Consultation fee - " + doctorName, 1, fee);
    }

    public InvoiceBuilder test(String name, BigDecimal price) {
        return item(ItemType.TEST, name, 1, price);
    }

    public InvoiceBuilder item(ItemType type, String description, int quantity, BigDecimal unitPrice) {
        if (quantity <= 0) {
            throw new IllegalArgumentException("Quantity must be positive");
        }
        if (unitPrice.signum() < 0) {
            throw new IllegalArgumentException("Price cannot be negative");
        }
        items.add(new InvoiceItem(type, description, quantity, unitPrice));
        return this;
    }

    public InvoiceBuilder discount(DiscountType type, BigDecimal value, String reason) {
        discounts.add(new Discount(type, value, reason));
        return this;
    }

    public Invoice build() {
        if (items.isEmpty()) {
            throw new IllegalStateException("An invoice needs at least one item");
        }
        return new Invoice(id, patientId, appointmentId, createdAt, items, discounts, List.of());
    }
}
