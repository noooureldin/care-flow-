package com.careflow.test;

import com.careflow.billing.InvoiceCalculator;
import com.careflow.billing.InvoiceTotals;
import com.careflow.model.*;
import com.careflow.queue.PriorityOrdering;
import com.careflow.queue.PriorityWithAgingOrdering;
import com.careflow.queue.QueueOrdering;
import com.careflow.util.Money;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.*;

/** Rules that must hold for any input, checked on thousands of random ones. */
public class PropertyTest {

    private final Random r = new Random(11);

    private BigDecimal money(int maxUnits) {
        return BigDecimal.valueOf(1 + r.nextInt(maxUnits * 100), 2);
    }

    private Invoice randomInvoice() {
        Invoice invoice = new Invoice("INV-X", "P-1", "A-1", LocalDateTime.of(2026, 12, 16, 10, 0), List.of(), List.of(), List.of());
        for (int i = r.nextInt(5); i > 0; i--) {
            invoice = invoice.withItem(new InvoiceItem(ItemType.values()[r.nextInt(ItemType.values().length)], "item", 1 + r.nextInt(5), money(500)));
        }
        for (int i = r.nextInt(4); i > 0; i--) {
            boolean percent = r.nextBoolean();
            invoice = invoice.withDiscount(new Discount(percent ? DiscountType.PERCENTAGE : DiscountType.FIXED,
                    percent ? BigDecimal.valueOf(1 + r.nextInt(100)) : money(300), ""));
        }
        for (int i = r.nextInt(4); i > 0; i--) {
            invoice = invoice.withPayment(new Payment(money(400), PaymentMethod.CASH, LocalDateTime.of(2026, 12, 16, 11, 0), "x"));
        }
        return invoice;
    }

    @Test
    public void invoiceTotalsAddUpForAnyItemsDiscountsAndPayments() {
        InvoiceCalculator calc = new InvoiceCalculator();
        for (int n = 0; n < 5000; n++) {
            Invoice invoice = randomInvoice();
            InvoiceTotals t = calc.totalsOf(invoice);
            String why = " for " + invoice;
            Check.that(t.total().signum() >= 0, "total is negative" + why);
            Check.that(t.total().compareTo(t.subtotal()) <= 0, "discounts raised the price" + why);
            Check.equal(0, t.subtotal().subtract(t.total()).compareTo(t.discount()));
            Check.that(t.remaining().signum() >= 0, "negative remaining" + why);
            Check.that(t.total().scale() == 2 && t.paid().scale() == 2 && t.remaining().scale() == 2, "amounts must have 2 decimals" + why);
            Check.equal(0, t.total().subtract(t.paid()).max(BigDecimal.ZERO).compareTo(t.remaining()));
            boolean fullyPaid = t.paid().compareTo(t.total()) >= 0;
            Check.equal(fullyPaid ? InvoiceStatus.PAID : t.paid().signum() == 0 ? InvoiceStatus.UNPAID : InvoiceStatus.PARTIALLY_PAID, t.status());
        }
    }

    @Test
    public void aDiscountOverOneHundredPercentCannotExistEvenIfAFileSaysSo() {
        Check.throwsException(IllegalArgumentException.class,
                () -> new Discount(DiscountType.PERCENTAGE, BigDecimal.valueOf(150), "bad file"));
    }

    private QueueEntry entry(int id, Priority priority, LocalDateTime queuedAt) {
        return new QueueEntry("Q-" + id, "A-" + id, "P-" + id, "D-1", "T" + id, priority, queuedAt, QueueStatus.WAITING, null, 0);
    }

    @Test
    public void everyQueueOrderingIsATotalOrderAndPriorityOrderingNeverServesALowerPriorityFirst() {
        LocalDateTime now = LocalDateTime.of(2026, 12, 16, 12, 0);
        for (int round = 0; round < 500; round++) {
            List<QueueEntry> entries = new ArrayList<>();
            for (int i = 0; i < 2 + r.nextInt(25); i++) {
                entries.add(entry(i, Priority.values()[r.nextInt(3)], now.minusMinutes(r.nextInt(300))));
            }
            for (QueueOrdering ordering : List.of(new PriorityOrdering(), new PriorityWithAgingOrdering(1 + r.nextInt(60)))) {
                List<QueueEntry> a = new ArrayList<>(entries), b = new ArrayList<>(entries);
                Collections.shuffle(a, r);
                Collections.shuffle(b, r);
                a.sort(ordering.comparator(now));
                b.sort(ordering.comparator(now));
                Check.equal(a, b);
            }
            List<QueueEntry> byPriority = new ArrayList<>(entries);
            byPriority.sort(new PriorityOrdering().comparator(now));
            for (int i = 1; i < byPriority.size(); i++) {
                QueueEntry before = byPriority.get(i - 1), after = byPriority.get(i);
                Check.that(before.priority().rank() >= after.priority().rank(), "a lower priority was served first");
                if (before.priority() == after.priority()) {
                    Check.that(!before.queuedAt().isAfter(after.queuedAt()), "equal priorities must keep arrival order");
                }
            }
        }
    }

    @Test
    public void whoeverWaitsLongEnoughIsEventuallyServedBeforeALaterUrgentArrival() {
        LocalDateTime now = LocalDateTime.of(2026, 12, 16, 12, 0);
        QueueOrdering aging = new PriorityWithAgingOrdering(10);
        QueueEntry old = entry(1, Priority.NORMAL, now.minusMinutes(25));
        QueueEntry urgent = entry(2, Priority.URGENT, now.minusMinutes(1));
        Check.that(aging.comparator(now).compare(old, urgent) < 0, "a normal patient who waited 25 minutes must go first");
        Check.that(new PriorityOrdering().comparator(now).compare(old, urgent) > 0, "without aging the urgent patient goes first");
    }

    @Test
    public void moneyRoundsToTwoDecimalsHalfUpAndNeverLosesACent() {
        for (int n = 0; n < 2000; n++) {
            BigDecimal a = BigDecimal.valueOf(r.nextInt(1_000_000), 3);
            Check.that(Money.scale(a).scale() == 2, "scale");
            Check.that(Money.scale(a).subtract(a).abs().compareTo(new BigDecimal("0.005")) <= 0, "rounded by more than half a cent");
        }
        Check.equal(new BigDecimal("0.01"), Money.scale(new BigDecimal("0.005")));
        Check.equal(new BigDecimal("0.00"), Money.scale(new BigDecimal("0.004")));
    }
}
