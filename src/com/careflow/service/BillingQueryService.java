package com.careflow.service;

import com.careflow.billing.InvoiceCalculator;
import com.careflow.dto.InvoiceView;
import com.careflow.model.Invoice;
import com.careflow.model.InvoiceStatus;
import com.careflow.repository.InvoiceRepository;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

/** Read-only access to invoices. */
public final class BillingQueryService {

    private final InvoiceRepository invoices;
    private final InvoiceCalculator calculator;
    private final ViewAssembler views;

    public BillingQueryService(InvoiceRepository invoices, InvoiceCalculator calculator, ViewAssembler views) {
        this.invoices = invoices;
        this.calculator = calculator;
        this.views = views;
    }

    /**
     * @param status filter by state, or null for all
     * @param query  matches invoice id or patient name; blank for all
     */
    public List<InvoiceView> list(InvoiceStatus status, String query) {
        String text = query == null ? "" : query.trim().toLowerCase(Locale.ROOT);
        List<Invoice> all = invoices.findAll();
        all.sort(Comparator.comparing(Invoice::createdAt).reversed().thenComparing(Invoice::id, Comparator.reverseOrder()));
        List<InvoiceView> result = new ArrayList<>();
        for (Invoice invoice : all) {
            InvoiceView view = views.invoice(invoice);
            boolean statusOk = status == null || view.totals().status() == status;
            boolean textOk = text.isEmpty() || invoice.id().toLowerCase(Locale.ROOT).contains(text)
                    || view.patientName().toLowerCase(Locale.ROOT).contains(text);
            if (statusOk && textOk) {
                result.add(view);
            }
        }
        return result;
    }

    public Optional<InvoiceView> find(String invoiceId) {
        return invoices.findById(invoiceId).map(views::invoice);
    }
}
