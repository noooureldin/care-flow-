package com.careflow.gui.screens;

import com.careflow.util.Messages;
import com.careflow.app.Application;
import com.careflow.dto.DiscountForm;
import com.careflow.dto.InvoiceView;
import com.careflow.dto.ServiceChargeForm;
import com.careflow.event.EventType;
import com.careflow.gui.components.AppButton;
import com.careflow.gui.components.Card;
import com.careflow.gui.components.Chip;
import com.careflow.gui.components.DataTable;
import com.careflow.gui.components.Fields;
import com.careflow.gui.components.FormDialog;
import com.careflow.gui.presenter.InvoiceSummary;
import com.careflow.gui.support.Formats;
import com.careflow.gui.support.Inputs;
import com.careflow.gui.support.Screen;
import com.careflow.gui.support.SimpleDocumentListener;
import com.careflow.gui.support.UiResults;
import com.careflow.model.Discount;
import com.careflow.model.DiscountType;
import com.careflow.model.InvoiceItem;
import com.careflow.model.InvoiceStatus;
import com.careflow.model.Payment;
import com.careflow.model.PaymentMethod;
import com.careflow.security.Permission;
import com.careflow.util.Money;
import com.careflow.util.Result;

import javax.swing.JComboBox;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextField;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** Invoices: browse and filter, inspect one, add charges, apply discounts, take payments. */
public class BillingScreen extends Screen {

    private final JTextField find = Fields.search("Search by patient or invoice number", 18);
    private final JComboBox<Object> statusFilter = Fields.combo(java.util.Arrays.<Object>asList("All statuses",
            InvoiceStatus.UNPAID, InvoiceStatus.PARTIALLY_PAID, InvoiceStatus.PAID),
            o -> o instanceof InvoiceStatus st ? st.label() : String.valueOf(o));
    private final DataTable<InvoiceView> invoices = new DataTable<>(
            new DataTable.Column<>("Invoice", v -> v.invoice().id(), 150),
            new DataTable.Column<>("Patient", InvoiceView::patientName, 150),
            new DataTable.Column<>("Date", v -> Formats.date(v.invoice().createdAt().toLocalDate()), 120),
            new DataTable.Column<>("Total", v -> money(v.totals().total()), 95),
            new DataTable.Column<>("Remaining", v -> money(v.totals().remaining()), 105),
            new DataTable.Column<>("Status", v -> new Chip(v.totals().status().label(), Formats.tone(v.totals().status())), 85));
    private final DataTable<InvoiceItem> items = new DataTable<>(
            new DataTable.Column<>("Description", i -> i.description(), 170),
            new DataTable.Column<>("Qty", i -> String.valueOf(i.quantity()), 55),
            new DataTable.Column<>("Unit Price", i -> money(i.unitPrice()), 105),
            new DataTable.Column<>("Amount", i -> money(i.amount()), 90));
    private final JPanel summary = new JPanel();
    private final InvoiceSummary presenter = new InvoiceSummary(this::money, Formats::dateTime);
    private final StatusPills pills = new StatusPills();
    private final JPanel invoiceHeader = new JPanel(new BorderLayout(12, 0));
    private final AppButton addService = AppButton.secondary("Add service");
    private final AppButton discount = AppButton.secondary("Apply discount");
    private final AppButton pay = AppButton.primary("Process Payment");

    public BillingScreen(Application app) {
        super(app, EventType.BILLING, EventType.CONSULTATIONS, EventType.PHARMACY);
        boolean manage = hospital.can(Permission.BILLING_MANAGE);
        addService.availableTo(manage, "Accountant");
        discount.availableTo(manage, "Accountant");
        pay.availableTo(manage, "Accountant");

        add(invoiceTitle(), BorderLayout.NORTH);
        add(invoiceList(), BorderLayout.CENTER);
        add(detailColumn(), BorderLayout.EAST);

        invoices.onSelect(this::show);
        addService.addActionListener(e -> invoices.selected().ifPresent(this::serviceDialog));
        discount.addActionListener(e -> invoices.selected().ifPresent(this::discountDialog));
        pay.addActionListener(e -> invoices.selected().ifPresent(this::paymentDialog));
        show(Optional.empty());
    }

    private Card invoiceList() {
        statusFilter.setFont(com.careflow.gui.theme.Theme.BODY);
        statusFilter.addActionListener(e -> reload());
        find.getDocument().addDocumentListener((SimpleDocumentListener) this::reload);
        JPanel tools = new JPanel(new BorderLayout(8, 0));
        tools.setOpaque(false);
        tools.add(find, BorderLayout.CENTER);
        tools.add(statusFilter, BorderLayout.EAST);
        Card card = new Card(new BorderLayout(0, 12), 16);
        card.add(tools, BorderLayout.NORTH);
        card.add(invoices.component(), BorderLayout.CENTER);
        return card;
    }

    private Card invoiceTitle() {
        invoiceHeader.setOpaque(false);
        Card card = new Card(new BorderLayout(), 14);
        card.add(invoiceHeader, BorderLayout.CENTER);
        card.add(pills, BorderLayout.EAST);
        return card;
    }

    /** The selected invoice: its items above, its payment summary and buttons below. */
    private JPanel detailColumn() {
        Card itemsCard = new Card(new BorderLayout(0, 8), 14);
        itemsCard.add(Fields.heading("Invoice Items"), BorderLayout.NORTH);
        itemsCard.add(items.component(), BorderLayout.CENTER);
        JPanel stack = new JPanel(new java.awt.GridLayout(2, 1, 0, 14));
        stack.setOpaque(false);
        stack.add(itemsCard);
        stack.add(paymentCard());
        JPanel detail = new JPanel(new BorderLayout(0, 14));
        detail.setOpaque(false);
        detail.add(stack, BorderLayout.CENTER);
        detail.setPreferredSize(new Dimension(400, 0));
        JPanel east = new JPanel(new BorderLayout(16, 0));
        east.setOpaque(false);
        east.add(detail, BorderLayout.CENTER);
        east.setBorder(javax.swing.BorderFactory.createEmptyBorder(0, 16, 0, 0));
        return east;
    }

    private Card paymentCard() {
        summary.setLayout(new javax.swing.BoxLayout(summary, javax.swing.BoxLayout.Y_AXIS));
        summary.setOpaque(false);
        JScrollPane summaryScroll = new JScrollPane(summary);
        com.careflow.gui.components.ModernScrollBarUI.apply(summaryScroll);
        summaryScroll.setBorder(null);
        summaryScroll.setOpaque(false);
        summaryScroll.getViewport().setOpaque(false);
        summaryScroll.setPreferredSize(new Dimension(0, 150));
        Card card = new Card(new BorderLayout(0, 10), 14);
        card.add(Fields.heading("Payment Summary"), BorderLayout.NORTH);
        card.add(summaryScroll, BorderLayout.CENTER);
        card.add(paymentButtons(), BorderLayout.SOUTH);
        return card;
    }

    private JPanel paymentButtons() {
        pay.setPreferredSize(new Dimension(0, 48));
        JPanel secondary = new JPanel(new java.awt.GridLayout(1, 2, 8, 0));
        secondary.setOpaque(false);
        secondary.add(addService);
        secondary.add(discount);
        JPanel buttons = new JPanel(new BorderLayout(0, 8));
        buttons.setOpaque(false);
        buttons.add(pay, BorderLayout.NORTH);
        buttons.add(secondary, BorderLayout.SOUTH);
        return buttons;
    }

    private String money(BigDecimal amount) {
        return Money.format(amount, hospital.currency());
    }

    private void show(Optional<InvoiceView> selection) {
        InvoiceView current = selection.orElse(null);
        addService.setEnabled(InvoiceSummary.canEdit(current));
        discount.setEnabled(InvoiceSummary.canEdit(current));
        pay.setEnabled(InvoiceSummary.canPay(current));
        items.setRows(selection.map(v -> v.invoice().items()).orElse(List.of()));
        summary.removeAll();
        invoiceHeader.removeAll();
        if (selection.isEmpty()) {
            invoiceHeader.add(Fields.muted("Select an invoice to see its items and payments."), BorderLayout.CENTER);
            pills.setActive(null);
            refresh();
            return;
        }
        InvoiceView v = selection.get();
        JPanel left = new JPanel();
        left.setOpaque(false);
        left.setLayout(new javax.swing.BoxLayout(left, javax.swing.BoxLayout.Y_AXIS));
        left.add(Fields.heading("Invoice " + v.invoice().id()));
        left.add(Fields.muted(v.patientName() + "  \u2022  " + Formats.date(v.invoice().createdAt().toLocalDate())));
        invoiceHeader.add(left, BorderLayout.CENTER);
        pills.setActive(v.totals().status());

        presenter.totals(v).forEach(l -> summary.add(line(l)));
        List<InvoiceSummary.Line> history = presenter.paymentHistory(v);
        if (!history.isEmpty()) {
            summary.add(javax.swing.Box.createVerticalStrut(8));
            summary.add(Fields.caption("Payment History"));
            history.forEach(l -> summary.add(line(l)));
        }
        refresh();
    }

    private void refresh() {
        summary.revalidate();
        summary.repaint();
        invoiceHeader.revalidate();
        invoiceHeader.repaint();
    }

    private static JPanel line(InvoiceSummary.Line content) {
        java.awt.Color tone = switch (content.tone()) {
            case GOOD -> com.careflow.gui.theme.Theme.SUCCESS;
            case BAD -> com.careflow.gui.theme.Theme.DANGER;
            case PLAIN -> null;
        };
        boolean bold = content.bold();
        JPanel row = new JPanel(new BorderLayout());
        row.setOpaque(false);
        row.setAlignmentX(0f);
        row.setBorder(javax.swing.BorderFactory.createEmptyBorder(4, 0, 4, 0));
        row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 30));
        javax.swing.JLabel l = new javax.swing.JLabel(content.label());
        l.setFont(bold ? com.careflow.gui.theme.Theme.BOLD : com.careflow.gui.theme.Theme.BODY);
        l.setForeground(com.careflow.gui.theme.Theme.MUTED);
        javax.swing.JLabel r = new javax.swing.JLabel(content.value());
        r.setFont(bold ? com.careflow.gui.theme.Theme.BOLD : com.careflow.gui.theme.Theme.BODY);
        r.setForeground(tone != null ? tone : com.careflow.gui.theme.Theme.HEADLINE);
        row.add(l, BorderLayout.WEST);
        row.add(r, BorderLayout.EAST);
        return row;
    }

    private void serviceDialog(InvoiceView view) {
        JTextField description = Fields.text(20);
        JTextField quantity = Fields.text(4);
        JTextField price = Fields.text(8);
        quantity.setText("1");
        Fields.Form form = new Fields.Form().add("Service", description).addPair("Quantity", quantity, "Unit price", price);
        form.setPreferredSize(new Dimension(420, 150));
        if (FormDialog.show(this, "Add service to " + view.invoice().id(), "Add", form, () -> {
            Inputs in = new Inputs();
            ServiceChargeForm data = new ServiceChargeForm(description.getText(), in.integer("Quantity", quantity.getText()),
                    in.decimal("Unit price", price.getText()));
            if (in.hasProblems()) {
                return Result.fail(in.problems());
            }
            Result<?> r = hospital.addServiceCharge(view.invoice().id(), data);
            if (r.isOk()) {
                UiResults.report(this, r, Messages.get("billing-screen.service-added"));
            }
            return r;
        })) {
            reload();
        }
    }

    private void discountDialog(InvoiceView view) {
        List<DiscountType> types = new ArrayList<>(List.of(DiscountType.values()));
        JComboBox<DiscountType> type = Fields.combo(types, DiscountType::label);
        JTextField value = Fields.text(8);
        JTextField reason = Fields.text(20);
        Fields.Form form = new Fields.Form().addPair("Type", type, "Value", value).add("Reason", reason);
        form.setPreferredSize(new Dimension(420, 150));
        if (FormDialog.show(this, "Apply discount to " + view.invoice().id(), "Apply", form, () -> {
            Inputs in = new Inputs();
            DiscountForm data = new DiscountForm((DiscountType) type.getSelectedItem(), in.decimal("Value", value.getText()),
                    reason.getText());
            if (in.hasProblems()) {
                return Result.fail(in.problems());
            }
            Result<?> r = hospital.applyDiscount(view.invoice().id(), data);
            if (r.isOk()) {
                UiResults.report(this, r, Messages.get("billing-screen.discount-applied"));
            }
            return r;
        })) {
            reload();
        }
    }

    private void paymentDialog(InvoiceView view) {
        JTextField amount = Fields.text(8);
        amount.setText(view.totals().remaining().toPlainString());
        JComboBox<PaymentMethod> method = Fields.combo(List.of(PaymentMethod.values()), PaymentMethod::label);
        Fields.Form form = new Fields.Form()
                .add("Remaining on this invoice: " + money(view.totals().remaining()), amount)
                .add("Payment method", method);
        form.setPreferredSize(new Dimension(420, 150));
        if (FormDialog.show(this, "Record payment for " + view.invoice().id(), "Record", form, () -> {
            Inputs in = new Inputs();
            BigDecimal value = in.decimal("Amount", amount.getText());
            if (in.hasProblems()) {
                return Result.fail(in.problems());
            }
            Result<?> r = hospital.recordPayment(view.invoice().id(), value, (PaymentMethod) method.getSelectedItem());
            if (r.isOk()) {
                UiResults.report(this, r, Messages.get("billing-screen.payment-recorded"));
            }
            return r;
        })) {
            reload();
        }
    }

    @Override
    public void reload() {
        InvoiceStatus status = statusFilter.getSelectedItem() instanceof InvoiceStatus s ? s : null;
        hospital.invoices(status, find.getText()).ifOk(invoices::setRows);
    }

    /** The three payment states side by side; the one the selected invoice is in is filled in. */
    private static final class StatusPills extends javax.swing.JComponent {
        private InvoiceStatus active;

        StatusPills() {
            setPreferredSize(new Dimension(420, 44));
        }

        void setActive(InvoiceStatus status) {
            this.active = status;
            repaint();
        }

        @Override
        protected void paintComponent(java.awt.Graphics g) {
            java.awt.Graphics2D g2 = (java.awt.Graphics2D) g.create();
            com.careflow.gui.theme.Theme.smooth(g2);
            g2.setFont(com.careflow.gui.theme.Theme.BOLD);
            java.awt.FontMetrics fm = g2.getFontMetrics();
            InvoiceStatus[] all = {InvoiceStatus.PAID, InvoiceStatus.PARTIALLY_PAID, InvoiceStatus.UNPAID};
            int gap = 10;
            int width = (getWidth() - gap * 2) / 3;
            for (int i = 0; i < all.length; i++) {
                int x = i * (width + gap);
                java.awt.Color tone = Formats.tone(all[i]).foreground;
                boolean on = all[i] == active;
                int y = (getHeight() - 38) / 2;
                if (on) {
                    g2.setColor(tone);
                    g2.fillRoundRect(x, y, width, 38, 38, 38);
                } else {
                    g2.setColor(com.careflow.gui.theme.Theme.FIELD);
                    g2.fillRoundRect(x, y, width, 38, 38, 38);
                    g2.setColor(com.careflow.gui.theme.Theme.FIELD_BORDER);
                    g2.drawRoundRect(x, y, width - 1, 37, 38, 38);
                }
                g2.setColor(on ? java.awt.Color.WHITE : tone);
                g2.fillOval(x + 14, getHeight() / 2 - 4, 8, 8);
                if (!on) {
                    g2.setColor(tone);
                    g2.fillOval(x + 14, getHeight() / 2 - 4, 8, 8);
                }
                g2.setColor(on ? java.awt.Color.WHITE : com.careflow.gui.theme.Theme.MUTED);
                String text = all[i].label();
                g2.drawString(text, x + 30 + (width - 30 - fm.stringWidth(text)) / 2 - 6,
                        (getHeight() - fm.getHeight()) / 2 + fm.getAscent());
            }
            g2.dispose();
        }
    }
}
