package com.busbook.exception;

public class ValidationException extends BusBookingException {
    public ValidationException(String message) { super(message, 400); }
}
