package com.busbook.exception;

/** Base checked exception for the whole app. Each subclass carries the HTTP status it maps to. */
public class BusBookingException extends Exception {
    private final int status;
    public BusBookingException(String message, int status) { super(message); this.status = status; }
    public int getStatus() { return status; }
}
