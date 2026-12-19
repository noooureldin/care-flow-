package com.careflow.billing;

/**
 * Decorator base: wraps another {@link Priced} and adjusts its amount.
 * New kinds of adjustment (a tax, an insurance share) are new subclasses;
 * nothing that already exists has to change (open/closed principle).
 */
public abstract class DiscountDecorator implements Priced {

    protected final Priced inner;

    protected DiscountDecorator(Priced inner) {
        this.inner = inner;
    }
}
