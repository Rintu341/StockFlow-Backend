package org.sujan.stockflow_backend.exception;

/** One message for every failure (wrong, expired, locked, unknown email) so it reveals nothing. */
public class InvalidCodeException extends RuntimeException {
    public InvalidCodeException() {
        super("That code is invalid or has expired. Request a new one if needed.");
    }
}
