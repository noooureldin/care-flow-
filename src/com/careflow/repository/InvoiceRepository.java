package com.careflow.repository;

import com.careflow.model.Discount;
import com.careflow.model.DiscountType;
import com.careflow.model.Invoice;
import com.careflow.model.InvoiceItem;
import com.careflow.model.ItemType;
import com.careflow.model.Payment;
import com.careflow.model.PaymentMethod;
import com.careflow.util.Csv;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

public final class InvoiceRepository extends CsvRepository<Invoice> {

    public InvoiceRepository() {
        super("invoices", "INV-", 1, 4);
    }

    @Override
    protected String[] header() {
        return new String[]{"id", "patientId", "appointmentId", "createdAt", "items", "discounts", "payments"};
    }

    @Override
    protected String[] toRow(Invoice inv) {
        List<String[]> items = new ArrayList<>();
        for (InvoiceItem i : inv.items()) {
            items.add(Row.of(i.type(), i.description(), i.quantity(), i.unitPrice()));
        }
        List<String[]> discounts = new ArrayList<>();
        for (Discount d : inv.discounts()) {
            discounts.add(Row.of(d.type(), d.value(), d.reason()));
        }
        List<String[]> payments = new ArrayList<>();
        for (Payment p : inv.payments()) {
            payments.add(Row.of(p.amount(), p.method(), p.paidAt(), p.receivedBy()));
        }
        return Row.of(inv.id(), inv.patientId(), inv.appointmentId(), inv.createdAt(),
                Csv.packRecords(items), Csv.packRecords(discounts), Csv.packRecords(payments));
    }

    @Override
    protected Invoice fromRow(Row r) {
        List<InvoiceItem> items = new ArrayList<>();
        for (Row i : r.nested(4)) {
            items.add(new InvoiceItem(i.choice(ItemType.class, 0), i.text(1), i.integer(2), i.money(3)));
        }
        List<Discount> discounts = new ArrayList<>();
        for (Row d : r.nested(5)) {
            discounts.add(new Discount(d.choice(DiscountType.class, 0), d.money(1), d.text(2)));
        }
        List<Payment> payments = new ArrayList<>();
        for (Row p : r.nested(6)) {
            payments.add(new Payment(p.money(0), p.choice(PaymentMethod.class, 1), p.dateTime(2), p.text(3)));
        }
        return new Invoice(r.text(0), r.text(1), r.text(2), r.dateTime(3), items, discounts, payments);
    }

    /** Invoice numbers look like INV-2026-0148 and restart every year. */
    public String nextIdForYear(int year) {
        String prefix = "INV-" + year + "-";
        int max = 0;
        for (Invoice invoice : findAll()) {
            if (invoice.id().startsWith(prefix)) {
                try {
                    max = Math.max(max, Integer.parseInt(invoice.id().substring(prefix.length())));
                } catch (NumberFormatException ignored) {
                    // not one of ours
                }
            }
        }
        return prefix + String.format("%04d", max + 1);
    }

    public Optional<Invoice> findByAppointment(String appointmentId) {
        return find(i -> i.appointmentId().equals(appointmentId)).stream().findFirst();
    }

    public List<Invoice> findForPatient(String patientId) {
        List<Invoice> result = find(i -> i.patientId().equals(patientId));
        result.sort(Comparator.comparing(Invoice::createdAt).reversed());
        return result;
    }
}
