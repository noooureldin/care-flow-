package com.careflow.gui.presenter;

import com.careflow.dto.InvoiceView;
import com.careflow.model.Discount;
import com.careflow.model.DiscountType;
import com.careflow.model.InvoiceStatus;
import com.careflow.model.Payment;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

/**
 * What the billing screen shows for one invoice and which actions it allows.
 * The screen only turns {@link Line}s into labels, so the wording, the order
 * and the rules for enabling buttons can be tested without a window.
 */
public final class InvoiceSummary {

    /** How a value is coloured: plain, good news (paid) or bad news (money still owed). */
    public enum Tone { PLAIN, GOOD, BAD }

    public record Line(String label, String value, Tone tone, boolean bold) {
    }

    private final Function<BigDecimal, String> money;
    private final Function<LocalDateTime, String> dateTime;

    public InvoiceSummary(Function<BigDecimal, String> money, Function<LocalDateTime, String> dateTime) {
        this.money = money;
        this.dateTime = dateTime;
    }

    /** Charges and discounts can be added to any invoice that is selected. */
    public static boolean canEdit(InvoiceView invoice) {
        return invoice != null;
    }

    /** A payment is only taken while something is still owed. */
    public static boolean canPay(InvoiceView invoice) {
        return invoice != null && invoice.totals().status() != InvoiceStatus.PAID;
    }

    public List<Line> totals(InvoiceView view) {
        List<Line> lines = new ArrayList<>();
        lines.add(new Line("Subtotal", money.apply(view.totals().subtotal()), Tone.PLAIN, false));
        for (Discount d : view.invoice().discounts()) {
            String what = d.type() == DiscountType.PERCENTAGE
                    ? d.value().stripTrailingZeros().toPlainString() + "%" : money.apply(d.value());
            String reason = d.reason().isBlank() ? "" : ", " + d.reason();
            lines.add(new Line("Discount (" + what + reason + ")", "", Tone.PLAIN, false));
        }
        lines.add(new Line("Discount", "- " + money.apply(view.totals().discount()), Tone.PLAIN, false));
        lines.add(new Line("Total", money.apply(view.totals().total()), Tone.PLAIN, true));
        lines.add(new Line("Paid", money.apply(view.totals().paid()), Tone.GOOD, false));
        lines.add(new Line("Remaining", money.apply(view.totals().remaining()),
                view.totals().remaining().signum() > 0 ? Tone.BAD : Tone.PLAIN, true));
        return lines;
    }

    public List<Line> paymentHistory(InvoiceView view) {
        List<Line> lines = new ArrayList<>();
        for (Payment p : view.invoice().payments()) {
            lines.add(new Line(dateTime.apply(p.paidAt()) + "  (" + p.method().label() + ")",
                    money.apply(p.amount()), Tone.PLAIN, false));
        }
        return lines;
    }
}
