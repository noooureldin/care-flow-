package com.careflow.exception;

/**
 * Root of the system's own exceptions.
 *
 * <p>Exceptions are used only for situations the caller cannot sensibly
 * prevent by checking first (storage failures, corrupt data). Expected
 * business problems are reported with {@code Result} instead.
 */
public class HospitalException extends RuntimeException {

    public HospitalException(String message) {
        super(message);
    }

    public HospitalException(String message, Throwable cause) {
        super(message, cause);
    }
}
