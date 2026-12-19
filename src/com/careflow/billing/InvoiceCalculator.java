package com.careflow.billing;

import com.careflow.model.Discount;
import com.careflow.model.Invoice;
import com.careflow.model.InvoiceStatus;
import com.careflow.model.Payment;
import com.careflow.util.Money;

import java.math.BigDecimal;
import java.util.List;

/**
 * The only place where invoice amounts are computed. It assembles the
 * decorator chain items -> discount -> discount ... and reads the result, so
 * the stored invoice never holds a total that could disagree with its items.
 */
public final class InvoiceCalculator {

    public InvoiceTotals totalsOf(Invoice invoice) {
        return totalsOf(invoice, invoice.discounts());
    }

    /** What the totals would be if {@code discounts} were applied instead of the stored ones. */
    public InvoiceTotals totalsOf(Invoice invoice, List<Discount> discounts) {
        BigDecimal subtotal = new ItemsSubtotal(invoice.items()).amount();
        BigDecimal total = chain(invoice, discounts).amount();
        BigDecimal paid = Money.ZERO;
        for (Payment payment : invoice.payments()) {
            paid = paid.add(payment.amount());
        }
        paid = Money.scale(paid);
        BigDecimal remaining = total.subtract(paid).max(Money.ZERO);
        return new InvoiceTotals(subtotal, Money.scale(subtotal.subtract(total)), total, paid, remaining,
                statusOf(total, paid));
    }

    private Priced chain(Invoice invoice, List<Discount> discounts) {
        Priced priced = new ItemsSubtotal(invoice.items());
        for (Discount discount : discounts) {
            priced = switch (discount.type()) {
                case PERCENTAGE -> new PercentageDiscount(priced, discount.value());
                case FIXED -> new FixedDiscount(priced, discount.value());
            };
        }
        return priced;
    }

    private InvoiceStatus statusOf(BigDecimal total, BigDecimal paid) {
        if (paid.compareTo(total) >= 0) {
            return InvoiceStatus.PAID;
        }
        return paid.signum() == 0 ? InvoiceStatus.UNPAID : InvoiceStatus.PARTIALLY_PAID;
    }
}
