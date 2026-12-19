package com.careflow.test;

import com.careflow.util.Result;

import java.util.Objects;

/** Small assertion helpers; a failed check throws {@link AssertionError} with a readable message. */
public final class Check {

    private Check() {
    }

    public static void that(boolean condition, String message) {
        if (!condition) {
            throw new AssertionError(message);
        }
    }

    public static void equal(Object expected, Object actual) {
        if (!Objects.equals(expected, actual)) {
            throw new AssertionError("expected <" + expected + "> but was <" + actual + ">");
        }
    }

    public static <T> T ok(Result<T> result) {
        if (result.isFailure()) {
            throw new AssertionError("expected success but got: " + result.errors());
        }
        return result.get();
    }

    /** The operation must fail and one of its messages must contain the given text (case-insensitive). */
    public static void rejected(Result<?> result, String messagePart) {
        if (result.isOk()) {
            throw new AssertionError("expected a failure containing \"" + messagePart + "\" but the operation succeeded");
        }
        String all = String.join(" | ", result.errors()).toLowerCase();
        if (!all.contains(messagePart.toLowerCase())) {
            throw new AssertionError("expected a message containing \"" + messagePart + "\" but got: " + result.errors());
        }
    }

    public static void throwsException(Class<? extends Throwable> type, Runnable action) {
        try {
            action.run();
        } catch (Throwable t) {
            if (type.isInstance(t)) {
                return;
            }
            throw new AssertionError("expected " + type.getSimpleName() + " but got " + t);
        }
        throw new AssertionError("expected " + type.getSimpleName() + " but nothing was thrown");
    }
}
