package com.careflow.exception;

/** A data file could not be read or written. */
public class PersistenceException extends HospitalException {

    public PersistenceException(String message) {
        super(message);
    }

    public PersistenceException(String message, Throwable cause) {
        super(message, cause);
    }
}
