package com.careflow.service.booking;

import java.util.Optional;

/**
 * Chain of Responsibility: one booking rule per class, linked in order.
 * The first rule that finds a problem stops the chain and its message goes to
 * the user. Adding a rule (for example "no booking on public holidays") means
 * writing one class and adding it to {@link BookingRules}; no existing rule or
 * service is modified.
 */
public abstract class BookingRule {

    private BookingRule next;

    /** Links the rule that runs after this one and returns it, so rules can be chained fluently. */
    public final BookingRule then(BookingRule following) {
        this.next = following;
        return following;
    }

    public final Optional<String> check(BookingContext context) {
        Optional<String> problem = verify(context);
        if (problem.isPresent() || next == null) {
            return problem;
        }
        return next.check(context);
    }

    /** @return a description of the problem, or empty when this rule is satisfied */
    protected abstract Optional<String> verify(BookingContext context);
}
