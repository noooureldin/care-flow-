package com.careflow.exception;

/** A stored row is malformed and cannot be turned back into an object. */
public class DataFormatException extends PersistenceException {

    public DataFormatException(String message) {
        super(message);
    }

    public DataFormatException(String message, Throwable cause) {
        super(message, cause);
    }
}
