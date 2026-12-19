package com.careflow.util;

import java.util.Collection;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Function;

/**
 * Outcome of a business operation: either a value or one or more
 * human-readable error messages.
 *
 * <p>Expected problems (bad input, violated business rules, denied access) are
 * reported through {@code Result} instead of exceptions, so ordinary control
 * flow stays ordinary control flow. Exceptions are reserved for genuinely
 * exceptional failures such as an unreadable data file.
 *
 * @param <T> type of the value carried by a successful result
 */
public final class Result<T> {

    private final T value;
    private final List<String> errors;

    private Result(T value, List<String> errors) {
        this.value = value;
        this.errors = errors;
    }

    public static <T> Result<T> ok(T value) {
        return new Result<>(value, List.of());
    }

    public static Result<Void> done() {
        return new Result<>(null, List.of());
    }

    public static <T> Result<T> fail(String message) {
        return new Result<>(null, List.of(message));
    }

    public static <T> Result<T> fail(Collection<String> messages) {
        if (messages.isEmpty()) {
            throw new IllegalArgumentException("A failure needs at least one message");
        }
        return new Result<>(null, List.copyOf(messages));
    }

    public boolean isOk() {
        return errors.isEmpty();
    }

    public boolean isFailure() {
        return !isOk();
    }

    /** Returns the value; calling this on a failure is a programming error. */
    public T get() {
        if (isFailure()) {
            throw new IllegalStateException("Result failed: " + message());
        }
        return value;
    }

    public T orElse(T fallback) {
        return isOk() && value != null ? value : fallback;
    }

    public List<String> errors() {
        return errors;
    }

    public String message() {
        return String.join("\n", errors);
    }

    /** Runs the action only when the result is a success; returns this result for chaining. */
    public Result<T> ifOk(Consumer<? super T> action) {
        if (isOk()) {
            action.accept(value);
        }
        return this;
    }

    public <R> Result<R> map(Function<? super T, ? extends R> mapper) {
        return isOk() ? Result.ok(mapper.apply(value)) : new Result<>(null, errors);
    }

    public <R> Result<R> flatMap(Function<? super T, Result<R>> mapper) {
        return isOk() ? mapper.apply(value) : new Result<>(null, errors);
    }

    /** Re-types a failure so it can be returned from a method with another result type. */
    public <R> Result<R> failureAs() {
        if (isOk()) {
            throw new IllegalStateException("Not a failure");
        }
        return new Result<>(null, errors);
    }
}
