package com.careflow.test;

import com.careflow.billing.InvoiceBuilder;
import com.careflow.billing.InvoiceCalculator;
import com.careflow.billing.InvoiceTotals;
import com.careflow.model.DiscountType;
import com.careflow.model.Invoice;
import com.careflow.model.InvoiceStatus;
import com.careflow.model.Payment;
import com.careflow.model.PaymentMethod;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** Invoice arithmetic: the calculator is the only place totals are computed. */
public class BillingTest {

    private final InvoiceCalculator calculator = new InvoiceCalculator();
    private final LocalDateTime when = LocalDateTime.of(2026, 12, 16, 10, 0);

    private InvoiceBuilder baseInvoice() {
        return new InvoiceBuilder("INV-2026-0001", "P-1001", when)
                .consultationFee("Ahmed Hassan", new BigDecimal("400"))
                .test("Blood test", new BigDecimal("150"));
    }

    private static BigDecimal money(String value) {
        return new BigDecimal(value).setScale(2);
    }

    @Test
    public void subtotalAddsEveryItem() {
        InvoiceTotals totals = calculator.totalsOf(baseInvoice().build());
        Check.equal(money("550"), totals.subtotal());
        Check.equal(money("550"), totals.total());
        Check.equal(InvoiceStatus.UNPAID, totals.status());
    }

    @Test
    public void percentageDiscountReducesTotal() {
        InvoiceTotals totals = calculator.totalsOf(baseInvoice().discount(DiscountType.PERCENTAGE, new BigDecimal("10"), "staff").build());
        Check.equal(money("495"), totals.total());
        Check.equal(money("55"), totals.discount());
    }

    @Test
    public void discountsStackInOrder() {
        InvoiceTotals totals = calculator.totalsOf(baseInvoice()
                .discount(DiscountType.PERCENTAGE, new BigDecimal("10"), "staff")
                .discount(DiscountType.FIXED, new BigDecimal("45"), "voucher").build());
        Check.equal(money("450"), totals.total());
    }

    @Test
    public void fixedDiscountNeverMakesTotalNegative() {
        InvoiceTotals totals = calculator.totalsOf(baseInvoice().discount(DiscountType.FIXED, new BigDecimal("9999"), "charity").build());
        Check.equal(money("0"), totals.total());
    }

    @Test
    public void statusFollowsPayments() {
        Invoice invoice = baseInvoice().build();
        Check.equal(InvoiceStatus.UNPAID, calculator.totalsOf(invoice).status());
        invoice = invoice.withPayment(new Payment(new BigDecimal("200"), PaymentMethod.CASH, when, "Tarek"));
        InvoiceTotals partial = calculator.totalsOf(invoice);
        Check.equal(InvoiceStatus.PARTIALLY_PAID, partial.status());
        Check.equal(money("350"), partial.remaining());
        invoice = invoice.withPayment(new Payment(new BigDecimal("350"), PaymentMethod.CARD, when, "Tarek"));
        Check.equal(InvoiceStatus.PAID, calculator.totalsOf(invoice).status());
    }

    @Test
    public void paymentOneCentShortIsStillPartial() {
        Invoice invoice = baseInvoice().build().withPayment(new Payment(new BigDecimal("549.99"), PaymentMethod.CASH, when, "Tarek"));
        Check.equal(InvoiceStatus.PARTIALLY_PAID, calculator.totalsOf(invoice).status());
    }
}
