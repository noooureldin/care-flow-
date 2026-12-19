package com.careflow.test;

import com.careflow.billing.InvoiceBuilder;
import com.careflow.billing.InvoiceCalculator;
import com.careflow.dto.InvoiceView;
import com.careflow.dto.PrescriptionLine;
import com.careflow.gui.presenter.CalendarRange;
import com.careflow.gui.presenter.InvoiceSummary;
import com.careflow.gui.presenter.PrescriptionDraft;
import com.careflow.gui.presenter.StaffView;
import com.careflow.gui.presenter.StockSeverity;
import com.careflow.model.DiscountType;
import com.careflow.model.Invoice;
import com.careflow.model.Medication;
import com.careflow.model.Payment;
import com.careflow.model.PaymentMethod;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import com.careflow.gui.presenter.CalendarRange.Mode;
import com.careflow.gui.presenter.Pagination;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.List;

/** Screen logic that has no Swing in it: paging and the dates a calendar view covers. */
public class PresenterTest {

    @Test
    public void paginationCountsPagesAndClampsOutOfRangePages() {
        Pagination p = new Pagination(9);
        p.show(5, 12);
        Check.equal(2, p.pages());
        Check.equal(1, p.current());
        Check.equal(10, p.firstShown());
        Check.equal(12, p.lastShown());
        Check.that(p.hasPrevious() && !p.hasNext(), "last page has only a previous page");
    }

    @Test
    public void anEmptyListHasOnePageAndShowsZero() {
        Pagination p = new Pagination(9);
        p.show(0, 0);
        Check.equal(1, p.pages());
        Check.equal(0, p.firstShown());
        Check.equal(0, p.lastShown());
        Check.equal(List.of(), p.slice(List.of()));
    }

    @Test
    public void sliceReturnsOnlyTheCurrentPage() {
        Pagination p = new Pagination(3);
        List<Integer> items = List.of(1, 2, 3, 4, 5, 6, 7);
        p.show(2, items.size());
        Check.equal(List.of(7), p.slice(items));
    }

    @Test
    public void pageSizeMustBePositive() {
        Check.throwsException(IllegalArgumentException.class, () -> new Pagination(0));
    }

    @Test
    public void weekViewRunsSaturdayToFriday() {
        CalendarRange r = new CalendarRange(LocalDate.of(2026, 12, 10), LocalDate::toString);
        r.setMode(Mode.WEEK);
        Check.equal(DayOfWeek.SATURDAY, r.from().getDayOfWeek());
        Check.equal(DayOfWeek.FRIDAY, r.to().getDayOfWeek());
        Check.equal(LocalDate.of(2026, 12, 5), r.from());
        Check.equal(LocalDate.of(2026, 12, 11), r.to());
    }

    @Test
    public void monthViewCoversTheWholeMonthAndShiftsByMonth() {
        CalendarRange r = new CalendarRange(LocalDate.of(2026, 1, 31), LocalDate::toString);
        r.setMode(Mode.MONTH);
        Check.equal(LocalDate.of(2026, 1, 1), r.from());
        Check.equal(LocalDate.of(2026, 1, 31), r.to());
        r.shift(1);
        Check.equal(LocalDate.of(2026, 2, 28), r.focus());
        Check.equal(LocalDate.of(2026, 2, 28), r.to());
    }

    @Test
    public void dayViewShiftsByOneDay() {
        CalendarRange r = new CalendarRange(LocalDate.of(2026, 12, 12), LocalDate::toString);
        r.shift(-1);
        Check.equal(LocalDate.of(2026, 12, 11), r.from());
        Check.equal(r.from(), r.to());
    }

    private static InvoiceView view(Invoice invoice) {
        return new InvoiceView(invoice, "Sara Mahmoud", new InvoiceCalculator().totalsOf(invoice));
    }

    private static final LocalDateTime WHEN = LocalDateTime.of(2026, 12, 12, 10, 0);

    private static Invoice invoice() {
        return new InvoiceBuilder("INV-1", "P-1001", WHEN).consultationFee("Ahmed Hassan", new BigDecimal("400")).build();
    }

    private static InvoiceSummary summary() {
        return new InvoiceSummary(m -> m.toPlainString(), LocalDateTime::toString);
    }

    @Test
    public void anUnpaidInvoiceCanBePaidAndAPaidOneCannot() {
        Invoice open = invoice();
        Check.that(InvoiceSummary.canPay(view(open)), "unpaid invoice accepts payment");
        Invoice paid = open.withPayment(new Payment(new BigDecimal("400"), PaymentMethod.CASH, WHEN, "Tarek"));
        Check.that(!InvoiceSummary.canPay(view(paid)), "paid invoice accepts nothing more");
        Check.that(InvoiceSummary.canEdit(view(paid)), "charges can still be added");
        Check.that(!InvoiceSummary.canPay(null) && !InvoiceSummary.canEdit(null), "no selection, no actions");
    }

    @Test
    public void summaryShowsRemainingInRedUntilItIsPaid() {
        var owed = summary().totals(view(invoice()));
        Check.equal(InvoiceSummary.Tone.BAD, owed.get(owed.size() - 1).tone());
        Invoice paid = invoice().withPayment(new Payment(new BigDecimal("400"), PaymentMethod.CASH, WHEN, "Tarek"));
        var settled = summary().totals(view(paid));
        Check.equal(InvoiceSummary.Tone.PLAIN, settled.get(settled.size() - 1).tone());
        Check.equal(1, summary().paymentHistory(view(paid)).size());
    }

    @Test
    public void summaryListsEachDiscountWithItsReason() {
        Invoice discounted = new InvoiceBuilder("INV-2", "P-1001", WHEN)
                .consultationFee("Ahmed Hassan", new BigDecimal("400"))
                .discount(DiscountType.PERCENTAGE, new BigDecimal("10"), "staff").build();
        Check.that(summary().totals(view(discounted)).stream()
                .anyMatch(l -> l.label().equals("Discount (10%, staff)")), "percentage discount line");
    }

    @Test
    public void draftNeedsSavingOnlyAfterAChangeAndOnlyWhenNotEmpty() {
        PrescriptionDraft draft = new PrescriptionDraft();
        PrescriptionLine line = new PrescriptionLine("M-1", "500mg", 2, 5, "", 10);
        Check.that(!draft.needsSaving(), "a fresh draft has nothing to save");
        draft.add(line);
        Check.that(draft.needsSaving(), "an added line is unsaved");
        draft.markSaved();
        Check.that(!draft.needsSaving(), "saved");
        draft.remove(line);
        Check.that(!draft.needsSaving(), "an emptied draft is not saved again");
        draft.load(java.util.List.of(line));
        Check.equal(1, draft.lines().size());
        Check.that(!draft.needsSaving(), "loaded lines are already saved");
    }

    @Test
    public void stockSeverityFollowsTheShareOfTheReorderLevel() {
        Check.equal(StockSeverity.OUT_OF_STOCK, StockSeverity.of(new Medication("M", "X", "", 0, 20, BigDecimal.ONE)));
        Check.equal(StockSeverity.CRITICAL, StockSeverity.of(new Medication("M", "X", "", 9, 20, BigDecimal.ONE)));
        Check.equal(StockSeverity.LOW, StockSeverity.of(new Medication("M", "X", "", 10, 20, BigDecimal.ONE)));
    }

    @Test
    public void staffViewWordsEachListAndItsToggle() {
        Check.equal("Add doctor", StaffView.DOCTORS.addLabel());
        Check.equal("Department profile", StaffView.DEPARTMENTS.profileTitle());
        Check.equal("Deactivate", StaffView.toggleLabel(true));
        Check.equal("Reactivate", StaffView.toggleLabel(false));
        Check.equal("Department deactivated", StaffView.DEPARTMENTS.toggledMessage(true));
        Check.equal("Doctor reactivated", StaffView.DOCTORS.toggledMessage(false));
        Check.equal("1 doctor", StaffView.teamSize(1));
        Check.equal("3 doctors", StaffView.teamSize(3));
    }
}
