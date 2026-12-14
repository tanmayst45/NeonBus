package com.busbook.exception;

/** Wraps SQLException so JDBC details never leak to the API; the original is kept as the cause for logs. */
public class DatabaseException extends BusBookingException {
    private static final long serialVersionUID = 1L;
    public DatabaseException(Throwable cause) { this("The database is having a moment, please try again", cause); }
    public DatabaseException(String message, Throwable cause) { super(message, 500); initCause(cause); }
}
